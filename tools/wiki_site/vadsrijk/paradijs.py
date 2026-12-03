"""
Het Piep Paradijs on guhs.nl/vadsrijk (user 2026-11-30): zone "?" behind the last spoiler step, "Continent met geheimen".

Everything of the place is ordinary site data with zone = stijl.PARADIJS_ZONE ("zone_piep", the game's own book page): zone card, NPCs,
quests, creatures, findables, secrets, craft spots, pets, mount, clothes. Its elements carry data-zone = stijl.PARADIJS (99), so every
list, chip, count, search and link hides it until that step, like the zones do. This module holds
  Paradijs     what the Java says about the place (spots, residents, finds, the album, the choir game), read with regexes
  vul()        puts it into the data of bron.Bron.build()
  zonder()     the data without the place (what the default map, vadsrijk.json and the counts use); the rest goes to data/paradijs.json
               and data/kaart_paradijs.js, which the map only fetches with the step on
  hub()        the zone page zones/zone_piep.html (+ a forward from the old zones/piepparadijs.html)
Closed in the game (GrauweNevel.PARADIJS_OPEN = false) = nothing of it on the site, the step included.

Not on the site at all (the mod's own rule): pp_verrekijker, the NPC outside that stares at the entrance without seeing it.
"""
import json
import math
import os
import re
import shutil

from . import stijl

ZONE, NR = stijl.PARADIJS_ZONE, stijl.PARADIJS
GEBIED = "piep_paradijs"        # the id of the place in the game's travel map (vadsrijk.kern.gebied.piep_paradijs)
KLEUR = "#d6458f"
JAVA = ("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk")
NIET = {"pp_verrekijker"}
BEELDEN = ("docs", "wiki", "vadsrijk_paradijs")
# creatures of the album that only live here (their names may tag a text as Paradise; the others are ordinary Guhs critters)
EIGEN = {"pluiseenhoorntje", "bellendraakje", "glimfeetje", "plonsje", "gouden_muisje", "regenboog_blub", "baby_eenhoorntje"}
SETS = [  # the finds of its quests: (kind, en, nl)
    ("pp_herinnering", "Memories of Oma Piep", "Herinneringen van Oma Piep"), ("pp_spaken", "Spokes of the mill wheel", "Spaken van het molenrad"),
    ("pp_kopjes", "Runaway teacups", "Weggerolde theekopjes"), ("pp_bloemspoor", "Flower hoofprints", "Hoefjes van bloemetjes"),
    ("pp_lampjes", "Little lamps", "Lampjes")]
INGANGEN = [("pp_ingang_west", "the west tunnel", "de westtunnel"), ("pp_ingang_zuid", "the south tunnel", "de zuidtunnel"),
            ("pp_ingang_noordoost", "the mountain pass", "de bergpas")]
GEHEIME_GROEPEN = {"pp_pluk_theetuin", "pp_pluk_bellendraak"}   # craft spots at a secret place: behind a click, like everywhere


def is_pp(x):
    """Is this id (a string) or thing (a dict) something of the Paradise?"""
    if isinstance(x, dict):
        return ZONE in (x.get("zone"), x.get("id")) or is_pp(x.get("id"))
    return bool(re.match(r"(?:\w+:)?pp_", str(x or "")))


def open_in_spel(root):
    try:
        with open(os.path.join(root, *JAVA, "indeling", "GrauweNevel.java"), encoding="utf-8") as f:
            return bool(re.search(r"PARADIJS_OPEN\s*=\s*true", f.read()))
    except OSError:
        return False


def _lees(root, *rel):
    try:
        with open(os.path.join(root, *JAVA, *rel), encoding="utf-8") as f:
            return f.read()
    except OSError:
        return ""


def _xyz(m, i=2):
    return [int(m[i]), int(m[i + 1]), int(m[i + 2])]


class Paradijs:
    """What the game's Java says about the place (the same rules as PpLevenPlekken / PpPlaatsen: the world's spot wins)."""

    def __init__(self, bron):
        self.bron, self.root = bron, bron.root
        wereld = {m[1]: _xyz(m) for m in re.finditer(r'"(pp_\w+)", new BlockPos\((-?\d+), (-?\d+), (-?\d+)\)', _lees(self.root, "piep", "wereld", "PpPlekken.java"))}
        j = _lees(self.root, "piep", "leven", "PpLevenPlekken.java")
        self.poi = dict(wereld)
        for m in re.finditer(r'\bnood\("(pp_\w+)", (-?\d+), (-?\d+), (-?\d+)\)', j):
            self.poi.setdefault(m[1], _xyz(m))
        for m in re.finditer(r'\bpoi\("(pp_\w+)", "(pp_\w+)", (-?\d+), (-?\d+), (-?\d+)\)', j):
            if m[1] not in wereld and m[2] in self.poi:
                self.poi[m[1]] = [a + b for a, b in zip(self.poi[m[2]], _xyz(m, 3))]
        self.npc = {}
        for m in re.finditer(r'\bnpc\("(pp_\w+)", "(pp_\w+)", (-?\d+), (-?\d+)\)', j):
            if m[2] in self.poi:
                x, y, z = self.poi[m[2]]
                self.npc[m[1]] = [x + int(m[3]), y, z + int(m[4])]
        self.vondst, self.vondst_quest = {}, {}
        for m in re.finditer(r'\bvondst\("(pp_\w+)", "(pp_\w+)", ([^;]*)\);', j):
            kort, d = m[1][3:], {}
            for i, p in enumerate(re.finditer(r'"(pp_\w+)", (-?\d+), (-?\d+)', m[3]), 1):
                x, y, z = self.poi[p[1]]
                d[f"{kort}_{i}"] = wereld.get(f"pp_vondst_{kort}_{i}", [x + int(p[2]), y, z + int(p[3])])
            self.vondst[m[1]], self.vondst_quest[m[1]] = d, m[2]
        lijsten = re.findall(r"for \(String id : new String\[\] \{([^}]*)\}\) \{\s*(\w+)\.put", j)
        per = {naam: re.findall(r'"(pp_\w+)"', ids) for ids, naam in lijsten}
        self.wijken, self.geheimen = per.get("WIJKEN", []), per.get("GEHEIMEN", [])
        self.kleedjes = [k for k in (f"pp_picknick_{i}" for i in range(1, 13)) if k in self.poi and "vadsrijk.pp_leven.plek." + k in bron.nl]
        # the knuffelalbum + where every species lives (PpPlaatsen: the groups' homes)
        try:
            with open(os.path.join(self.root, "src", "main", "resources", "data", "guhs", "vadsrijk", "piep", "album.json"), encoding="utf-8") as f:
                self.album = json.load(f)["soorten"]
        except (OSError, ValueError, KeyError):
            self.album = []
        pj = _lees(self.root, "piep", "wezens", "PpPlaatsen.java")
        render = {m[1]: _xyz(m) for m in re.finditer(r'\br\("(pp_\w+)", (-?\d+), (-?\d+), (-?\d+)\)', pj)}
        self.thuis = {}
        for m in re.finditer(r'\b(?:t|klein)\("([\w|]+)", (-?\d+), (-?\d+), \d+, PpSoort\.(\w+), (\d+), [\d.]+f?\)', pj):
            ids = m[1].split("|")
            pos = next((self.poi[i] for i in ids if i in self.poi), None) or next((render[i] for i in ids if i in render), None)
            if pos:
                self.thuis.setdefault(m[4].lower(), []).append(dict(poi=ids[-1], pos=[pos[0] + int(m[2]), pos[1], pos[2] + int(m[3])], aantal=int(m[5])))
        bj = _lees(self.root, "piep", "wezens", "PpBewoners.java")
        self.kans = {k: float(v) for k, v in re.findall(r"KANS_(\w+) = ([\d.]+)", bj)}
        for rare, gewoon in (("gouden_muisje", "muisje"), ("regenboog_blub", "blub"), ("baby_eenhoorntje", "pluiseenhoorntje")):
            self.thuis.setdefault(rare, self.thuis.get(gewoon, []))
        wj = _lees(self.root, "piep", "wezens", "PpWezens.java")
        self.actie_pet = dict(re.findall(r'pet\("(\w+)", "(pp_\w+)"', wj))
        self.pets = list(self.actie_pet.values())
        kj = _lees(self.root, "piep", "leven", "PpKoortje.java")
        nj = _lees(self.root, "piep", "leven", "PpNpcs.java")
        wijs = re.search(r"WIJS = \{([\d, ]+)\}", kj)
        st = re.search(r"punten >= (\d+) \? 3 : punten >= (\d+) \? 2", kj)
        genoeg = re.search(r"GENOEG = (\d+)", kj)
        koor = re.search(r"\bKOOR = List\.of\(([^)]*)\)", nj)
        self.koor = dict(wijs=[int(x) for x in wijs[1].split(",")] if wijs else [], genoeg=int(genoeg[1]) if genoeg else 0,
                         twee=int(st[2]) if st else 0, drie=int(st[1]) if st else 0, leden=re.findall(r'"(pp_\w+)"', koor[1]) if koor else [])
        mj = _lees(self.root, "piep", "sfeer", "KaasMaken.java")
        dr = re.search(r"DRAAIEN = (\d+), RUST = 20 \* (\d+)", mj)
        self.kaas = dict(draaien=int(dr[1]), rust=int(dr[2])) if dr else dict(draaien=0, rust=0)
        bel = re.search(r"BELONING = (\d+)", _lees(self.root, "piep", "leven", "PpBoek.java"))
        self.beloning = int(bel[1]) if bel else 0
        mat = _lees(self.root, "ambacht", "Materialen.java")
        self.materialen = re.findall(r'\bparadijs\("(\w+)"', re.sub(r"private static void paradijs\([^)]*\)", "", mat))
        # what its dishes do (Eten.java / Brouwsels.java)
        ej, dj = _lees(self.root, "ambacht", "Eten.java"), _lees(self.root, "ambacht", "Brouwsels.java")
        self.eten = {m[1]: [[a.lower(), int(b)] for a, b in re.findall(r"Stat\.(\w+), (\d+)", m[2])]
                     for m in re.finditer(r'\bg\("(\w+)", \d+, Stats\.van\(([^)]*)\)', ej)}
        self.drank = {m[1]: int(m[2]) for m in re.finditer(r'\bd\("(\w+)", \d+, (\d+),', dj)}
        for wat, ok in (("spots (PpPlekken)", wereld), ("residents", self.npc), ("finds", self.vondst), ("album", self.album), ("homes", self.thuis),
                        ("quarters", self.wijken), ("secrets", self.geheimen), ("pets", self.pets), ("the choir game", self.koor["wijs"] and self.koor["leden"])):
            if not ok:
                bron.notes.append(f"paradijs: no {wat} parsed from the Java")

    def statics(self):
        """Like the evaluated *Plekken classes of vindplekken.Gids (positions as tuples)."""
        return dict(NPC={k: tuple(v) for k, v in self.npc.items()}, POI={k: tuple(v) for k, v in self.poi.items()},
                    VONDST={k: {a: tuple(b) for a, b in v.items()} for k, v in self.vondst.items()}, VONDST_QUEST=dict(self.vondst_quest))

    def plek(self, pid):
        """(nl, en) name of a spot."""
        return self.bron.tx("vadsrijk.pp_leven.plek." + pid, self.bron.t("vadsrijk.npc.plek.poi." + pid, "") or pid)

    def dichtst(self, pos):
        """The id of the quarter (or secret) nearest to a position."""
        return min(self.wijken, key=lambda w: math.hypot(self.poi[w][0] - pos[0], self.poi[w][2] - pos[2]), default=None)


def lees(bron):
    """The Paradijs of this game, or None while it is closed."""
    return Paradijs(bron) if open_in_spel(bron.root) else None


# ---- data ---------------------------------------------------------------------------------------------------------------------
def zone(bron):
    nl, en = bron.tx("vadsrijk.voltooiing.zone." + ZONE, "Het Piep Paradijs")
    return dict(id=ZONE, nr=NR, naam=nl, naam_en=en, lv=None, kleur=KLEUR, hub=GEBIED, ring=GEBIED, gebieden=[GEBIED])


def gebied(bron):
    """The basin as one area (a circle round the lake, the ring's inner radius)."""
    from . import nevel
    r = nevel.Nevel(bron.root, True).ringmaat
    cx, cz, ri = int(r["RING_X"]), int(r["RING_Z"]), int(r["RING_RI"])
    nl, en = bron.tx("vadsrijk.kern.gebied." + GEBIED, "Het Piep Paradijs")
    return dict(id=GEBIED, naam=nl, naam_en=en, zone=ZONE, lv=None, stad=False, doos=[cx - ri, cz - ri, cx + ri, cz + ri],
                laag=dict(min_y=40, max_y=200, cx=cx, cz=cz, r_min=0, r_max=ri))


def punten(P):
    """Map points: the quarters (Plekjes) and the picnic blankets of the Verkenningsboek."""
    out = []
    for ids, soort in ((P.wijken, "wijk"), (P.kleedjes, "kleedje")):
        for i in ids:
            out.append(dict(id=f"{ZONE}:{i}", soort=soort, zone=ZONE, pos=list(P.poi[i]), naam=P.plek(i)[0], gebied=GEBIED,
                            url=f"zones/{ZONE}.html#{i}"))
    return out


def wezens(P):
    """The knuffelalbum as creatures (peaceful: pet them)."""
    b, out = P.bron, []
    for a in P.album:
        i = a["id"]
        k = "vadsrijk.pp_wezens."
        nl, en = b.tx(k + "soort." + i, i)
        hn, he = b.tx(k + "hint." + i, "")
        wn, we = b.tx(k + "weetje." + i, "")
        kans = {"gouden_muisje": P.kans.get("GOUD"), "regenboog_blub": P.kans.get("REGENBOOG"), "baby_eenhoorntje": P.kans.get("BABY")}.get(i)
        out.append(dict(id="pp_" + i, kort="pp_" + i, naam=nl, zone=ZONE, tip="", critter=True, lv=None, elementen=[], elite=0, gebieden=[GEBIED],
                        respawn_s=None, aantal_spawners=0, loot=None, gewoon=i not in EIGEN,
                        vriend=dict(naam_en=en, hint=hn, hint_en=he, weetje=wn, weetje_en=we, zeldzaam=bool(a.get("zeldzaam")), kans=kans, thuis=P.thuis.get(i, []))))
    return out


def geheimen_lijst(P):
    """The three secrets, for the Verkenningsboek mirror and the map's secrets layer."""
    out = []
    for i in P.geheimen:
        nl, en = P.plek(i)
        out.append(dict(zone=ZONE, soort="geheim", id=f"{ZONE}:geheim:{i}", naam=nl, naam_en=en, tekst=P.bron.t("vadsrijk.pp_leven.geheim.tekst." + i, ""),
                        pos=list(P.poi[i]), gebied=GEBIED, gebied_naam=P.plek(P.dichtst(P.poi[i]))[0], beloning="Een vinkje in je Verkenningsboek (telt mee voor 100%)."))
    return out


def actie_beloning(P, qd):
    """What a quest gives besides xp and coins: [["pet", id]] / [["rijdier", "pluiseenhoorn"]]."""
    k, _, v = (qd.get("actie_klaar") or "").partition(":")
    if k == "pp_huisdier" and v in P.actie_pet:
        return [["huisdier", P.actie_pet[v]]]
    return [["rijdier", "pluiseenhoorn"]] if k == "pp_rijdier" else []


def recept_van_hier(r, materialen):
    return any(opties and all(i in materialen for i in opties) for _n, opties in r.get("in_id", []))


def merk(bron, data):
    """Marks (zone = zone_piep) the things of shared lists that belong to the Paradise; leaves them out while it is closed."""
    P = bron.paradijs
    dicht = P is None
    if dicht:
        mat = re.findall(r'\bparadijs\("(\w+)"', _lees(bron.root, "ambacht", "Materialen.java"))
    else:
        mat = P.materialen

    def doe(lijst, hoort):
        uit = []
        for x in lijst:
            if hoort(x):
                if dicht:
                    continue
                x["zone"] = ZONE
            uit.append(x)
        return uit
    data["huisdieren"] = doe(data.get("huisdieren", []), lambda h: is_pp(h["id"]))
    data["rijdieren"] = doe(data.get("rijdieren", []), lambda r: r["id"] == "pluiseenhoorn")
    am = data.get("ambachten") or {}
    if am.get("recepten"):
        am["recepten"] = doe(am["recepten"], lambda r: recept_van_hier(r, set(mat)))
    kl = data.get("kleding") or {}
    if kl.get("dingen"):
        kl["dingen"] = doe(kl["dingen"], lambda d: "Piep Paradijs" in (d.get("bron") or ""))
    if dicht:
        ((data.get("rij_uiterlijk") or {}).get("vacht") or {}).pop("pluiseenhoorn", None)


def voeg_data(bron):
    """data["paradijs"]: what only the zone page needs."""
    P = bron.paradijs
    return dict(poi=P.poi, wijken=P.wijken, kleedjes=P.kleedjes, geheimen=P.geheimen, koor=P.koor, kaas=P.kaas, beloning=P.beloning, materialen=P.materialen,
                kans=P.kans, pets=P.pets, eten=P.eten, drank=P.drank, namen=[P.bron.t("item.guhs.vr_amb_" + m, m) for m in P.materialen])


def zonder(d):
    """A copy of the site data without anything of the Paradise."""
    def schoon(x):
        if isinstance(x, list):
            return [schoon(y) for y in x if not (isinstance(y, dict) and is_pp(y)) and not (isinstance(y, str) and is_pp(y))]
        if isinstance(x, dict):
            return {k: schoon(v) for k, v in x.items() if not (k in ("paradijs", GEBIED) or is_pp(k))}
        return x
    uit = {k: (v if k in ("vertaal", "meta") else schoon(v)) for k, v in d.items() if k != "paradijs"}
    ru = uit.get("rij_uiterlijk") or {}
    if isinstance(ru.get("vacht"), dict):
        ru["vacht"].pop("pluiseenhoorn", None)
    if isinstance(ru.get("prestaties"), list):
        ru["prestaties"] = [p for p in ru["prestaties"] if "Pluiseenhoorn" not in p]
    namen = set((d.get("paradijs") or {}).get("namen", [])) | {r["naam"] for r in (d.get("ambachten") or {}).get("recepten", []) if is_pp(r)}
    for z in uit.get("boek") or []:   # (the Ambachten book lists every zone's spots, materials and dishes)
        if z["zone"] == "zone_ambachten":
            z["categorieen"] = [dict(c, dingen=[x for x in c["dingen"] if x["naam"] not in namen and not re.search(r"pp_|Piep Paradijs", json.dumps(x))])
                                for c in z["categorieen"] if "Paradijs" not in c["naam"]]
    return uit


def alleen(d):
    """The other half: what data/paradijs.json holds."""
    uit = {k: [x for x in v if isinstance(x, dict) and is_pp(x)] for k, v in d.items() if isinstance(v, list)}
    uit = {k: v for k, v in uit.items() if v}
    uit["recepten"] = [r for r in (d.get("ambachten") or {}).get("recepten", []) if is_pp(r)]
    uit["kleding"] = [r for r in (d.get("kleding") or {}).get("dingen", []) if is_pp(r)]
    uit["paradijs"] = d.get("paradijs")
    return uit


# ---- files --------------------------------------------------------------------------------------------------------------------
def beelden(b):
    """Copies docs/wiki/vadsrijk_paradijs (pictures + the map layer) into the site; b.renders gets the friends."""
    bron = os.path.join(b.root, *BEELDEN)
    img = os.path.join(b.out, "img", "paradijs")
    os.makedirs(img, exist_ok=True)
    if not os.path.isdir(bron):
        b.notities.append("paradijs: docs/wiki/vadsrijk_paradijs missing (python tools/wiki_site/vadsrijk/paradijsbeelden.py + kaart.py --paradijs)")
        return
    for f in os.listdir(bron):
        if not f.endswith(".webp"):
            continue
        if f == "kop.webp":
            shutil.copyfile(os.path.join(bron, f), os.path.join(b.out, "img", f"kop_{ZONE}.webp"))
        elif f.startswith("vriend_"):
            os.makedirs(os.path.join(b.out, "img", "renders"), exist_ok=True)
            n = "wezen_pp_" + f[7:]
            shutil.copyfile(os.path.join(bron, f), os.path.join(b.out, "img", "renders", n))
            b.renders[n[:-5]] = n
        else:
            shutil.copyfile(os.path.join(bron, f), os.path.join(img, f))
            b.pp_beeld.add(f[:-5])
    for iid in ["vr_amb_" + m for m in b.d["paradijs"]["materialen"]] + ["vr_amb_eten_paradijstaartje", "vr_amb_eten_piepkaasfondue", "vr_amb_drank_bloesemthee",
                                                                        "oorstrikje_roze", "vr_item_zadel_pluiseenhoorn"]:
        png = b._item_textuur(iid)
        if png:
            shutil.copyfile(png, os.path.join(img, iid + ".png"))
            b.pp_beeld.add(iid)
    for k in (b.d.get("kleding") or {}).get("dingen", []):
        png = os.path.join(b.root, "src", "main", "resources", "assets", "guhs", "textures", "item", "vr_t_kleding", f"{k['soort']}_{k['id']}.png")
        if is_pp(k) and os.path.exists(png):
            n = f"vr_t_kleding_{k['soort']}_{k['id']}"
            shutil.copyfile(png, os.path.join(img, n + ".png"))
            b.pp_beeld.add(n)
    kt = os.path.join(bron, "kaart", "tegels")
    if os.path.isdir(kt):
        shutil.copytree(kt, os.path.join(b.out, "kaart", "paradijs"), dirs_exist_ok=True)


def kaartinfo(root):
    try:
        with open(os.path.join(root, *BEELDEN, "kaart", "kaart.json"), encoding="utf-8") as f:
            return json.load(f)
    except (OSError, ValueError):
        return None


def kaart_js(b, dmap):
    """data/kaart_paradijs.js (the map's own data of the place) + data/paradijs.json."""
    from .pages import slug
    d, info = b.d, kaartinfo(b.root)
    with open(os.path.join(dmap, "paradijs.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(alleen(d), f, ensure_ascii=False, indent=1)
    if not info:
        b.notities.append("paradijs: no map layer (python tools/wiki_site/vadsrijk/kaart.py --paradijs)")
        return
    z = next(x for x in d["zones"] if x["id"] == ZONE)
    qg = {}
    for q in d["quests"]:
        if q["zone"] == ZONE and q.get("gever_pos"):
            n = b.npc.get(q["gever"])
            e = qg.setdefault(q["gever"], dict(id=q["gever"], naam=n["naam"] if n else q["gever"], pos=q["gever_pos"], zone=ZONE, hoofd=False, quests=[]))
            e["quests"].append(dict(titel=q["titel"], url=f"quests/{slug(q['id'])}.html"))
    vr = []
    for w in d["wezens"]:
        v = w.get("vriend")
        if v and not v["zeldzaam"]:
            for i, t_ in enumerate(v["thuis"], 1):
                vr.append(dict(id=f"vriend-{w['kort']}-{i}", naam=w["naam"], zone=ZONE, pos=t_["pos"], tekst=v["hint"], url=f"wezens/{slug(w['kort'])}.html"))
    js = dict(laag=["Friends (knuffelalbum)", "Vriendjes (knuffelalbum)"], link=["In the knuffelalbum", "In het knuffelalbum"], kaart={k: info[k] for k in ("x0", "z0", "x1", "z1")}, zonekleur={ZONE: z["kleur"], GEBIED: z["kleur"]},
              zones=[dict(id=GEBIED, nr=NR, naam=z["naam"], lv=None, mid=info["mid"], omtrek=info["omtrek"])], gebieden=[], steden=[], bazen=[], routes=[],
              geheimen={}, punten=[p for p in d["punten"] if p["zone"] == ZONE], questgevers=list(qg.values()), vrienden=vr,
              geheimpunten=[dict(id=g["id"].replace(":", "-"), soort=g["soort"], naam=g["naam"], pos=g["pos"], zone=ZONE, beloning=g["beloning"])
                            for g in d.get("geheimen_lijst", []) if g["zone"] == ZONE])
    with open(os.path.join(dmap, "kaart_paradijs.js"), "w", encoding="utf-8", newline="\n") as f:
        f.write("window.VR_KAART_PP=" + json.dumps(js, ensure_ascii=False, separators=(",", ":")) + ";\n")


# ---- the pages ----------------------------------------------------------------------------------------------------------------
def hub(b, z):
    """zones/zone_piep.html: the zone page of the place, with the same tabs as a zone (and no extra spoiler clicks, except the way in
    and the true secrets)."""
    from . import ambachtgids, vindplekken
    from .pages import ESC, STAT, t, p, feiten, filterbalk, spoiler, slug
    P = f"zones/{ZONE}.html"
    D, B = b.d["paradijs"], b.bron_tx
    qs = [q for q in b.d["quests"] if q["zone"] == ZONE]
    npcs = [n for n in b.d["npcs"] if n["zone"] == ZONE]
    vr = [w for w in b.d["wezens"] if w.get("vriend")]
    gewoon, zeld = [w for w in vr if not w["vriend"]["zeldzaam"]], [w for w in vr if w["vriend"]["zeldzaam"]]

    def tx(key):
        nl, en = B(key)
        return t(en, nl)

    def img(naam, klasse, alt=""):
        return f'<img class="{klasse}" src="../img/paradijs/{naam}" alt="{ESC(alt)}" loading="lazy">'

    def foto(pid, alt, klasse="pp-foto"):
        return img(f"foto_{pid[3:]}.webp", klasse, alt) if "foto_" + pid[3:] in b.pp_beeld else ""

    def ico(iid):
        return img(iid + ".png", "pp-ico") if iid in b.pp_beeld else ""

    def kaart(pid):
        return b.l_kaart(D["poi"].get(pid), P)
    # ---- overview
    info = feiten([(t("Zone", "Zone"), "?"), (t("Levels", "Levels"), t("none: come as you are", "geen: kom zoals je bent")), (t("Quests", "Questjes"), str(len(qs))),
                   (t("Characters", "Personages"), str(len(npcs))), (t("Friends", "Vriendjes"), f"{len(gewoon)} + {len(zeld)}"),
                   (t("Places", "Plekjes"), str(len(D["wijken"]))), (t("Picnic blankets", "Picknickkleedjes"), str(len(D["kleedjes"]))),
                   (t("Secrets", "Geheimen"), str(len(D["geheimen"])))])
    intro = p(ESC("Somewhere on the mainland there is a place without fights, without levels and without a quest to get in: an old refuge of pieppiepmuisjes, "
                  "Blubs, guhs and every sweet critter, hidden in a ring of mountains. Whoever finds the way may stay. There is one rule: ") + f"<i>{ESC(B('vadsrijk.pp_leven.sst.titel')[1])}</i>.",
              ESC("Ergens op het vasteland ligt een plek zonder gevechten, zonder levels en zonder quest om binnen te komen: een oud toevluchtsoord van pieppiepmuisjes, "
                  "Blubs, guhs en alle lieve beestjes, verstopt in een kring van bergen. Wie de weg vindt, mag blijven. Er is maar één regel: ") + f"<i>{ESC(B('vadsrijk.pp_leven.sst.titel')[0])}</i>.")
    weg = p(ESC("Follow the water that runs east from De Vadsstroom, to the foot of the mountain ring. Stepping stones lead to a curtain of falling water; behind it is a "
                "tunnel. Swim or walk through it. There are two more ways in: a tunnel in the south and a goat path over the mountains in the north-east."),
            ESC("Volg het water dat vanaf De Vadsstroom naar het oosten loopt, tot de voet van de kring van bergen. Stapstenen brengen je naar een gordijn van vallend "
                "water; daarachter zit een tunnel. Zwem of loop erdoorheen. Er zijn nog twee wegen naar binnen: een tunnel in het zuiden en een geitenpaadje over de bergen in het noordoosten."))
    weg += "<ul>" + "".join(f"<li>{t(en[:1].upper() + en[1:], nl[:1].upper() + nl[1:])} ({t('just inside', 'net binnen')}): {kaart(i)}</li>" for i, en, nl in INGANGEN if i in D["poi"]) + "</ul>"
    weg += p(ESC("Your first visit gives you a title card, a page of its own in your Verkenningsboek (B) and the place on your travel map."),
             ESC("Je eerste bezoek geeft een titelkaart, een eigen bladzijde in je Verkenningsboek (B) en de plek op je reiskaart."))
    wat = ("<ul>" + "".join(f"<li>{t(en, nl)}</li>" for en, nl in (
        ("No hostile creatures, no bosses, nobody can be hurt: here you only pet (right-click).", "Geen vijandige wezens, geen bazen, niemand kan pijn hebben: hier wordt alleen geaaid (rechtsklik)."),
        ("A picnic blanket is a rest spot (you wake up there if you faint) and a travel spot: right-click one and pick another.",
         "Een picknickkleedje is een rustplek (je wordt er wakker als je flauwvalt) en een reisplek: rechtsklik er een en kies een ander."),
        ("Lie in a hammock or soak in the bubble bath: 5 minutes of lighter paws (a little speed).", "Luier in een hangmat of week in het bubbelbad: 5 minuten lichtere pootjes (iets sneller)."),
        ("Pet everyone: your knuffelalbum fills up, and a full album gives you a mount.", "Aai iedereen: zo raakt je knuffelalbum vol, en een vol album geeft je een rijdier."),
        ("At dusk the glimfeetjes come out, and the lake gets its lights.", "In de schemering komen de glimfeetjes tevoorschijn, en gaan de lampjes rond het meertje aan."))) + "</ul>")
    plekjes = "".join(f'<div class="kaartje" id="{w}">{foto(w, B("vadsrijk.pp_leven.plek." + w)[0])}<h3>{tx("vadsrijk.pp_leven.plek." + w)}</h3>'
                      + "".join(f'<p class="game-text">{ESC(B(k)[0])}</p>' for k in ("vadsrijk.pp_leven.moment." + w[3:], "vadsrijk.pp_leven.moment." + w) if b.heeft(k))
                      + f"<p>{kaart(w)}</p></div>" for w in D["wijken"])
    kleed = "".join(f'<tr id="{k}"><td>{tx("vadsrijk.pp_leven.plek." + k)}</td><td>{kaart(k)}</td></tr>' for k in D["kleedjes"])
    doen = "".join(f'<tr><td>{tx("vadsrijk.pp_leven.doen." + i)}</td><td class="game-text">{tx("vadsrijk.pp_leven.doen." + i + ".hint")}</td></tr>'
                   for i in ("koortje", "plukken", "vissen", "honing", "fruit"))
    K = D["koor"]
    noten = [ESC(b.npc[x]["naam"]) if x in b.npc else "?" for x in K["leden"]]
    koor = p(ESC(f"Ask Zangmeester Bubbelbas in the Zangkom to sing, then stand in the lilac ring on the stage, right between the five Blubs (from there you reach them all). "
                 f"After four counts the tune starts: {len(K['wijs'])} beats, five Blubs with one note each. The Blub whose turn it is "
                 f"glows; right-click it while it glows. Right on the beat = 2 points, a little early or late = 1, the wrong Blub or nothing = 0. From {K['genoeg']} of the {len(K['wijs']) * 2} "
                 f"points the whole choir sings along and it counts for good (★); {K['twee']} points = ★★, {K['drie']} points = ★★★. Try as often as you like, and stay close to the stage."),
             ESC(f"Vraag Zangmeester Bubbelbas in de Zangkom om te zingen en ga dan in de lila kring op het podium staan, midden tussen de vijf Blubs (van daar tik je ze allemaal aan). "
                 f"Na vier tellen begint het wijsje: {len(K['wijs'])} tellen, vijf Blubs met elk één noot. De Blub die aan de beurt is, "
                 f"licht op; rechtsklik hem zolang hij licht. Precies op de tel = 2 punten, iets te vroeg of te laat = 1, de verkeerde Blub of niets = 0. Vanaf {K['genoeg']} van de {len(K['wijs']) * 2} "
                 f"punten zingt het hele koortje mee en telt het voorgoed (★); {K['twee']} punten = ★★, {K['drie']} punten = ★★★. Je mag het zo vaak proberen als je wilt, maar blijf in de buurt van het podium."))
    if noten:
        koor += spoiler("<p><b>" + " ".join(noten[i] for i in K["wijs"]) + "</b></p>", "The conductor's crib sheet: click for the tune", "Het spiekbriefje van de dirigent: klik voor het wijsje")
    kaas = p(ESC(f"In the Muisjesmolen stands a little cheese mill: turn it {D['kaas']['draaien']} times (right-click) and a Piepkaasje rolls out. Then the milk needs {D['kaas']['rust']} seconds of rest."),
             ESC(f"In de Muisjesmolen staat een kaasmolentje: draai er {D['kaas']['draaien']} keer aan (rechtsklik) en er rolt een Piepkaasje uit. Daarna moet de melk {D['kaas']['rust']} tellen stremmen."))
    tl = b.heeft("gui.guhs.titels.naam.vr_vriend_van_het_paradijs")
    titel = B("gui.guhs.titels.naam.vr_vriend_van_het_paradijs")[0] if tl else "Vriend van het Paradijs"
    munt = f"{D['beloning'] // 10000} {{g}} {D['beloning'] // 100 % 100} {{z}}"
    hon = p(ESC(f"Everything on the book page done: the title {titel} and {munt.format(g='gold', z='silver')}. The wardrobe gets the Bloemenkransje at 50 % and the Muisjesoortjes at 100 %. "
                "Pets, the mount and the rare friends are extra: they do not count for the percentage."),
            ESC(f"Alles van de boekbladzijde gedaan: de titel {titel} en {munt.format(g='goud', z='zilver')}. In de Kledingkast komen het Bloemenkransje (50 %) en de Muisjesoortjes (100 %). "
                "Huisdieren, het rijdier en de zeldzame vriendjes zijn extra: die tellen niet mee voor het percentage."))
    ov = (f'<div class="tw"><div>{foto("pp_overzicht", z["naam"], "pp-foto groot")}{intro}'
          + spoiler(weg, "How do you get in? Click to spoil it", "Hoe kom je er? Klik om het te verklappen")
          + f'<h2>{t("What it is", "Wat het is")}</h2>{wat}'
          f'<h2 id="activiteiten">{t("Things to do", "Wat er te doen is")}</h2><div class="tscroll"><table class="data"><tbody>{doen}</tbody></table></div>'
          f'<h3 id="koortje">{tx("vadsrijk.pp_leven.koor.titel")}</h3>{koor}<h3>{t("The cheese mill", "Het kaasmolentje")}</h3>{kaas}'
          f'<h2 id="honderd">50 % {t("and", "en")} 100 %</h2>{hon}'
          f'</div><aside class="zij"><div class="kaartje">{info}<p><a class="knop" href="../kaart.html?plek={GEBIED}">{t("On the map", "Op de kaart")}</a></p></div></aside></div>'
          f'<h2 id="plekjes">{t("Places", "Plekjes")}</h2><div class="grid">{plekjes}</div>'
          f'<h2 id="kleedjes">{tx("vadsrijk.pp_leven.cat.kleedje")}</h2><div class="tscroll"><table class="data"><thead><tr><th>{t("Blanket", "Kleedje")}</th><th>{t("Where", "Waar")}</th></tr></thead><tbody>{kleed}</tbody></table></div>')
    tabs = [("overzicht", "Overview", "Overzicht", None, ov)]
    # ---- quests
    vh = p(ESC("Little quests, without a single fight and without a level. You can take them in any order, unless one follows another."),
           ESC("Kleine questjes, zonder ook maar één gevecht en zonder level. Je mag ze in elke volgorde doen, behalve als er een op een andere volgt."))
    vh += f'<h2>{t("Every quest", "Alle questjes")}</h2>' + filterbalk("#zq", None, teller="quests") + b.quest_tabel(qs, "zq", P, met_zone=False, per=30)
    vh += (f'<h2>{t("How it began", "Hoe het begon")}</h2>'
           + p(ESC("Long ago the Mikas wanted to turn everything grey: everything soft was too soft for them. So the mice, the Blubs and the little guhs walked away. They followed the water, "
                   "because water always knows a sweet spot, and found a ring of mountains: too high for grey boots, just right for small paws. The Mikas never found them. They always looked up, at "
                   "how big they could become, and whoever wants to get in here has to bend down."),
               ESC("Lang geleden wilden de Mika's alles grauw maken: alles wat zacht was, was hun te zacht. Dus liepen de muisjes, de Blubs en de kleine guhs weg. Ze volgden het water, want water kent "
                   "altijd een lief plekje, en vonden een kring van bergen: te hoog voor grauwe laarzen, precies goed voor kleine pootjes. De Mika's hebben ze nooit gevonden. Die keken altijd omhoog, naar "
                   "hoe groot ze konden worden, en wie hier binnen wil, moet bukken.")))
    tabs.append(("verhaal", "Story", "Verhaal", len(qs), vh))
    tabs.append(("personages", "Characters", "Personages", len(npcs), filterbalk("#zn", None, teller=t("characters", "personages")) + b.npc_tabel(npcs, "zn", P, met_zone=False, per=30)))
    # ---- friends
    def kaartje(w):
        v = w["vriend"]
        n = f'../wezens/{slug(w["kort"])}.html'
        return (f'<div class="kaartje"><a href="{n}">{b.render("wezen_" + w["kort"], P, "", w["naam"])}</a><div><h3><a href="{n}">{t(v["naam_en"], w["naam"])}</a></h3>'
                f'<p>{t(v["hint_en"], v["hint"])}</p></div></div>')
    fr = p(ESC(f"Right-click to pet, at any time. Every kind counts once; all {len(gewoon)} of them = a full album (the quest Iedereen geaaid of Burgemuis Kaasje gives the Pluiseenhoorn). "
               "Hitting does nothing at all. Some are shy: walk softly, or sneak."),
           ESC(f"Rechtsklik is aaien, wanneer je maar wilt. Elke soort telt één keer; alle {len(gewoon)} = een vol album (de quest Iedereen geaaid van Burgemuis Kaasje geeft de Pluiseenhoorn). "
               "Slaan doet helemaal niets. Sommige zijn verlegen: loop zachtjes, of sluip."))
    fr += f'<div class="pp-album">{"".join(kaartje(w) for w in gewoon)}</div>'
    fr += (f'<h2>{t("Rare friends", "Zeldzame vriendjes")}</h2>' + p(ESC("A bonus: they do not count for a full album. A group gets a new chance when you have been away for a while."),
                                                                  ESC("Een extraatje: ze tellen niet mee voor een vol album. Een groepje krijgt een nieuwe kans als je een tijdje weg bent geweest."))
           + f'<div class="pp-album">{"".join(kaartje(w) for w in zeld)}</div>')
    tabs.append(("vriendjes", "Friends", "Vriendjes", len(vr), fr))
    # ---- secrets and findables
    vs = [s for s in (b.d.get("vindplekken") or []) if s["zone"] == ZONE]
    gh = p(ESC("What the quests send you looking for, with coordinates. Above them the three secrets, each behind a click; the rest of the Verkenningsboek is on the Secrets page."),
           ESC("Waar de questjes je naar laten zoeken, met coördinaten. Daarboven de drie geheimen, elk achter een klik; de rest van het Verkenningsboek staat op de Geheimen-pagina."))
    gh += f'<p><a class="knop" href="../geheimen/index.html#{ZONE}">{t("The Verkenningsboek of this place", "Het Verkenningsboek van deze plek")}</a></p>'
    for g in D["geheimen"]:
        e = next(x for x in b.d["geheimen_lijst"] if x["id"] == f"{ZONE}:geheim:{g}")
        gh += (f'<details class="spoiler geheim"><summary>??? <span class="muted">{tx("vadsrijk.pp_leven.hint." + g)}</span></summary>{foto(g, e["naam"])}<p><b>{t(e["naam_en"], e["naam"])}</b></p>'
               f'<p class="game-text">{ESC(e["tekst"])}</p><p>{b.l_kaart(e["pos"], P)}</p></details>')
    if vs:
        gh += f'<h2>{t("Finds of the quests", "Vondsten van de questjes")}</h2>' + filterbalk("#zv", None, extra=vindplekken.doel_select(vs, "zv"), teller=t("spots", "plekken")) + vindplekken.tabel(b, vs, "zv", P, met_zone=False, per=30)
    tabs.append(("geheimen", "Secrets", "Geheimen", len(D["geheimen"]) + sum(len(s["dingen"]) for s in vs), gh))
    amb = ambachtgids.zone_tab(b, z, P)
    if amb:
        tabs.append(("ambacht", "Crafts", "Ambacht", amb[0], amb[1]))
    # ---- things
    g = ambachtgids.gids_van(b)
    pets = "".join(f'<div class="kaartje">{img(f"pet_{h}.webp", "render klein") if "pet_" + h in b.pp_beeld else ""}<h3>{tx(f"vadsrijk.huisdier.{h}.naam")}</h3>'
                   f'<p>{tx(f"vadsrijk.huisdier.{h}.tekst")}</p><p><b>{t("Always", "Altijd")}:</b> {ESC(B(f"vadsrijk.huisdier.{h}.altijd")[0].replace("%%", "%"))}</p>'
                   + "".join(f'<p><b>Quest:</b> {b.l_quest(q["id"], P)}</p>' for q in qs if ["huisdier", h] in q["beloning"].get("extra", [])) + "</div>" for h in D["pets"])
    r = next((x for x in b.d["rijdieren"] if x["id"] == "pluiseenhoorn"), None)
    rij = ""
    if r:
        vachten = "".join(f'<figure>{img(f"rijdier_{c}.webp", "")}<figcaption>{tx("vadsrijk.rijdier.vacht.pluiseenhoorn." + c)}</figcaption></figure>'
                          for c in ("naturel", "bloesem", "munt", "nachtparel") if "rijdier_" + c in b.pp_beeld)
        rij = (f'<div class="kaartje"><h3>{ico("vr_item_zadel_pluiseenhoorn")}{ESC(r["naam"])}</h3><p>{ESC(r["tekst"])}</p><p><b>Quest:</b> '
               + ", ".join(b.l_quest(q["id"], P) for q in qs if ["rijdier", "pluiseenhoorn"] in q["beloning"].get("extra", [])) + f'</p><div class="pp-vachten">{vachten}</div></div>')
    kled = "".join(f'<tr><td>{ico("vr_t_kleding_" + k["soort"] + "_" + k["id"])}{ESC(k["naam"])}</td><td>{ESC(k["bron"])}</td></tr>' for k in (b.d.get("kleding") or {}).get("dingen", []) if is_pp(k))
    mats = "".join(f'<tr><td>{ico("vr_amb_" + m)}{tx("item.guhs.vr_amb_" + m)}</td><td class="game-text">{tx("item.guhs.vr_amb_" + m + ".uitleg")}</td></tr>' for m in D["materialen"])

    def doet(rc):
        doel = rc["doel"]
        if doel in D["eten"] and rc["soort"] == "eten":
            return ", ".join(f"{t(*STAT.get(s, (s, s)))} +{n}" for s, n in D["eten"][doel])
        if doel in D["drank"] and rc["soort"] == "drank":
            return t(f"gives you {D['drank'][doel]} Vads", f"geeft je {D['drank'][doel]} Vads")
        return t("decoration for home", "versiering voor thuis") if rc["soort"] == "post" else ""
    icoon = {"paradijstaartje": "vr_amb_eten_paradijstaartje", "piepkaasfondue": "vr_amb_eten_piepkaasfondue", "bloesemthee": "vr_amb_drank_bloesemthee", "post_oorstrikje": "oorstrikje_roze"}
    rec = "".join(f'<tr><td>{ico(icoon.get(rc["id"], ""))}<a href="../ambachten/index.html#r-{rc["id"]}">{g.recept_naam(rc)}</a>{" x" + str(rc["aantal"]) if rc["aantal"] > 1 else ""}</td>'
                  f'<td>{t(ambachtgids.AMB_EN[rc["ambacht"]], ambachtgids.AMB_NL[rc["ambacht"]])} {rc["level"]}</td><td>{g.ingr(rc)}</td><td>{doet(rc)}</td></tr>'
                  for rc in (b.d.get("ambachten") or {}).get("recepten", []) if is_pp(rc))
    sp = (f'<h2 id="huisdieren">{t("Pets", "Huisdieren")}</h2><div class="grid">{pets}</div><h2 id="rijdier">{t("Mount", "Rijdier")}</h2>{rij}'
          f'<h2 id="kleding">{t("Wardrobe", "Kledingkast")}</h2><div class="tscroll"><table class="data"><tbody>{kled}</tbody></table></div>'
          f'<h2 id="materialen">{t("Materials", "Materialen")}</h2><div class="tscroll"><table class="data"><tbody>{mats}</tbody></table></div>'
          f'<h2 id="recepten">{t("Recipes", "Recepten")}</h2><p class="muted">{t("They appear in your Ambachtenboek once you have found the place.", "Ze staan in je Ambachtenboek zodra je de plek gevonden hebt.")}</p>'
          f'<div class="tscroll"><table class="data"><thead><tr><th>{t("Recipe", "Recept")}</th><th>{t("Craft", "Ambacht")}</th><th>{t("Needs", "Nodig")}</th><th>{t("What it does", "Wat het doet")}</th></tr></thead><tbody>{rec}</tbody></table></div>')
    tabs.append(("spullen", "Things", "Spullen", None, sp))
    balk = "".join(f'<button type="button" role="tab" aria-controls="{i}" aria-selected="{"true" if k == 0 else "false"}">{t(en, nl)}' + (f' <span class="n">{c}</span>' if c else "") + "</button>"
                   for k, (i, en, nl, c, _) in enumerate(tabs))
    panelen = "".join(f'<section class="tabpaneel" id="{i}" role="tabpanel">{h}</section>' for i, _, _, _, h in tabs)
    kop = f'<img src="../img/kop_{ZONE}.webp" alt="" style="width:100%;border-radius:16px" width="1024" height="160">' if os.path.exists(os.path.join(b.out, "img", f"kop_{ZONE}.webp")) else ""
    main = (f'<div class="hub">{b.hubmenu(ZONE)}<div><div data-zone="{NR}">{kop}<h1>{ESC(z["naam"])} <small class="muted">{t("zone", "zone")} ? &middot; {t("hidden, on the continent", "verborgen, op het continent")}</small></h1>'
            f'<div class="vr-tabs"><div class="tabbalk" role="tablist" aria-label="Zone ?">{balk}</div>{panelen}</div></div>'
            f'<div class="verstopt-zone" data-zone="{NR}">{t("This page is hidden by your spoiler setting (top right).", "Deze pagina is verborgen door je spoilerinstelling (rechtsboven).")}</div></div></div>')
    b.schrijf(P, z["naam"], z["naam_en"], main, "zones/index.html", geheim=True)
    doel = f"{ZONE}.html"   # the address of the old page (1.11.2)
    b.schrijf("zones/piepparadijs.html", z["naam"], z["naam_en"], f'<p><a class="knop" href="{doel}">{t("Continue", "Verder")}</a></p>', "zones/index.html", geheim=True,
              head=f'<meta http-equiv="refresh" content="0; url={doel}">', script=f"<script>location.replace('{doel}'+location.hash);</script>")
