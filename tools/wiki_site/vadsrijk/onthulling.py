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
# in ANY zone's text: the names that are the reveals themselves
OVERAL = re.compile(r"Brie van Bluf|Lange Vinger|Generaal Brie|Rijdende Burcht|Doornguhsje|Doornslot|nog lang en vadsig")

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
    return False


def zone_van(x):
    """The zone of a thing; things without one (pets, mounts, clothes) by their id: z8_/vr_z8_ = zone 8, z9_ = zone 9."""
    z = _zone(x)
    if z:
        return z
    m = re.match(r"(?:vr_)?z([89])", _id(x))
    return f"zone{m[1]}" if m else ""


def _schoon_regels(zone, regels):
    """Dialogue lines [[who, name, text], ...]: a line that tells too much becomes one neutral line (once)."""
    uit, weg = [], False
    for r in regels or []:
        if verboden(zone, r[2]) or verboden(zone, r[1]):
            if not weg:
                uit.append(["verteller", "Verteller", VERKLAPT_NL])
            weg = True
            continue
        uit.append(r)
    return uit


def pas_toe(bron, data):
    """Scrubs `data` (Bron.build's result) in place; returns the notes for the build report."""
    notes = []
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
        if nid in WEVERS_NPC or nid in Z8_NA_NPC or nid.startswith(Z8_RAID):
            continue
        if nid in DOORN_NPC:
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
    for q in data.get("quests", []):
        z = _zone(q)
        if q["id"] in DOORN_QUEST:
            q["soort"] = "geheim"
        for k in ("tekst", "bezig"):
            if verboden(z, q.get(k)):
                q[k] = VERKLAPT_NL
        if verboden(z, q.get("titel")):
            q["titel"] = "???"
        for d in q.get("doelen", []):
            if verboden(z, d.get("tekst")):
                d["tekst"] = VERKLAPT_NL
            for p in d.get("plekken") or []:
                if verboden(z, p.get("label")) or verboden(z, p.get("label_en")):
                    p["label"] = p["label_en"] = None
        for k in ("aanbod", "klaar", "onderweg"):
            if q.get(k):
                q[k] = _schoon_regels(z, q[k])
        b = q.get("beloning") or {}
        b["items"] = [x for x in b.get("items", []) if not verboden(z, x[0])]
    # -- areas: the sleeping castle has no name until you find it
    for g in data.get("gebieden", []):
        if g["id"] in DOORN_GEBIED:
            g["naam"] = g["naam_en"] = "???"
    # -- guide topics, lore
    data["gids"] = [g for g in data.get("gids", []) if g["id"] not in Z8_GIDS_WEG | Z9_GIDS_WEG
                    and not verboden(_gids_zone(g), g.get("titel")) and not verboden(_gids_zone(g), g.get("tekst"))]
    data["lore"] = [x for x in data.get("lore", []) if not verboden(_zone(x), x.get("titel")) and not verboden(_zone(x), x.get("tekst"))]
    # -- the book mirror: a row that names it becomes ??? with a neutral hint
    for z in data.get("boek", []):
        zz = "zone8" if z["zone"].startswith("zone8") else "zone9" if z["zone"].startswith("zone9") else ""
        for c in z.get("categorieen", []):
            for e in c.get("dingen", []):
                if verboden(zz, e.get("naam")) or verboden(zz, e.get("en")) or (zz == "zone9" and DOORN.search(e.get("hint") or "")):
                    e.update(naam="???", en="???", geheim=True, hint=DOORN_HINT if zz == "zone9" else "", hint_en="", tekst="", beloning="", pos=None)
                elif verboden(zz, e.get("hint")) or verboden(zz, e.get("tekst")):
                    e.update(hint="", hint_en="", tekst="")
    # -- secrets list, finds
    data["geheimen_lijst"] = [g for g in data.get("geheimen_lijst", []) if not (verboden(_zone(g), g.get("naam")) or verboden(_zone(g), g.get("tekst")))]
    for s in data.get("vindplekken") or []:
        s["dingen"] = [x for x in s.get("dingen", []) if not (verboden(_zone(s), x.get("naam")) or verboden(_zone(s), x.get("tekst")))]
    # -- items, creatures, bosses, pets, mounts, clothes, recipes: by name and text (any zone may name a zone-8/9 thing)
    for i in data.get("items", []):
        z = _zone(i)
        i["flavour"] = [f for f in i.get("flavour", []) if not verboden(z, f)]
    data["items"] = [i for i in data.get("items", []) if not verboden(_zone(i), i.get("naam"))]
    for w in data.get("wezens", []):
        if verboden(_zone(w), w.get("tip")):
            w["tip"] = ""
    for b in data.get("bazen", []):
        for k in ("tip", "tip2"):
            if verboden(_zone(b), b.get(k)):
                b[k] = ""
    pz = {h["id"]: f"zone{m[1]}" for h in (bron.rt or {}).get("huisdieren", []) for m in [re.search(r"vr_z([89])_", str(h.get("baas") or ""))] if m}
    rz = {"ridderpaard": "zone8", "reuzenzwaan": "zone8", "zeepkist": "zone8", "pompoenkoets": "zone9", "voorleesboek": "zone9"}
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
    data["vertaal"] = {k: v for k, v in vt.items() if not re.search(r"z8raid|raid8|z8verhaal\.(na|onthuld)|z9verhaal\.(brief|scene)", k)
                       and not (k.startswith("loot:") and k[5:] in weg_items)
                       and not verboden("zone8" if "z8" in k else "zone9" if "z9" in k else "", v)}
    # -- the title Nerd: kept, but "nog niet te verdienen" (BOUWPLAN 2.4)
    notes.append(f"onthulling: zone-8 raid behind the reveal ({len(raid_items)} raid items on the spoiler card only); Doornguhsje ???")
    return notes


def _gids_zone(g):
    m = re.match(r"z(\d)_", g.get("id") or "")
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


# ---- the release check -----------------------------------------------------------------------------------------------------------
# words that must never be readable without a click on the published site (zone1check --release greps them per page)
NOOIT = re.compile(r"Brie van Bluf|Lange Vinger|Drukduim|Maarschalk|\bNiks\b(?= en Noppes)|\bNoppes\b|"
                   r"nog lang en vadsig|In goud\. .?vadsig|Sla zachtjes om|Toen viel de inkt om")
ACHTER_KLIK = re.compile(r"Doornguhsje|Doornslot|Rijdende Burcht|Generaal Brie|Grote Stempel")


def controle(tekst):
    """The forbidden words in a text that is readable without a click: [(word, 'nooit'|'klik')]."""
    uit = [(m, "nooit") for m in sorted(set(NOOIT.findall(tekst)))]
    uit += [(m, "klik") for m in sorted(set(ACHTER_KLIK.findall(tekst)))]
    return uit


def lek(site):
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
                g = controle(" ".join(z.tekst))
            else:
                g = controle(ruw)
            if g:
                uit.append((os.path.relpath(pth, site).replace("\\", "/"), g))
    return uit


def wiki_weg(site):
    """The main wiki (/wiki/, tools/make_wiki_site.py) builds a page for every vr_ item, block and creature: the ones that would give a
    reveal away go (poort.filter_wiki, at every --open-zones): the raid's things and trophy, the post-raid and sleeping-castle NPCs, the
    weavers, and any page whose title or text says one of the reveal names."""
    weg = []
    for pid, pg in site.pages.items():
        low = pid.lower()
        if re.search(r"z8raid|trofee_raid8|z8_brie_na|z9_npc_(doornguhsje|geeuw|wekker|niks|noppes)|z9_slaapmuts", low):
            weg.append(pid)
            continue
        if "vr_z8" in low or "vr_z9" in low or "vadsrijk" in low:
            tekst = " ".join([pg.title or "", pg.title_en or "", pg.lead_nl or "", pg.lead_en or ""] + [str(v) for _, _, v in pg.infobox]
                             + [x[3] for x in pg.sections])
            if NOOIT.search(tekst) or OVERAL.search(tekst):
                weg.append(pid)
    return weg
