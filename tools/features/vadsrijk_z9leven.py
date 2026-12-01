"""
Zone 9 Het Opengeslagen Boek, slice leven (Java: feature/vadsrijk/zone9/leven, ambacht/Zone9Haken, stadsleven/Lezers, geluid/GeluidPlan).

  - sounds.json (add-only): 9 area themes (the page has a night version), 2 town tunes, the wolf (theme, last phase, granny, fanfare), 2
    stingers, 4 beds + their now-and-then sounds, the town's sounds, the rustle of a page;
  - the icons of the dishes and the drink, the texts: the town, its newspaper, the readers, the gathering groups, the recipes.
The OGGs are committed; make them with (SoundFont GeneralUser GS: GUHS_SF2, see maak_muziek.py)
  python tools/vadsrijk/geluid/boek.py
  python tools/vadsrijk/geluid/boek_sfeer.py
The gossip roddel.z9.0..9 is verhaal's (vadsrijk_z9verhaal.py). Texts: Dutch, en_us the same Dutch.
Standalone from the project root:  PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_z9leven.py
"""
import json
import os

A = os.path.join("src", "main", "resources", "assets", "guhs")
SND = os.path.join(A, "sounds", "vadsrijk")
L = "vadsrijk.z9leven."
STAD = "z9_boekenlegger"

GEBIED = ["boek_papier", "boek_papier_nacht", "boek_vouw", "boek_inkt", "boek_dut", "boek_huisjes", "boek_hof", "boek_water", "boek_wonder"]
STINGERS = ["slotregel", "ezelsoor"]
BEDDEN = ["papier", "papiernacht", "inkt", "dut"]
LOS = {"ritsel": 4, "omslaan": 3, "krabbel": 3, "inktdrup": 3, "snurk": 3, "pers": 2, "vogel": 4, "belletje": 3, "krekel": 2}


def f(soort, w=1, vol=1.0, pitch=1.0):
    return [{"name": f"guhs:vadsrijk/sfeer/{soort}_{i}", "weight": w, "volume": vol, "pitch": pitch} for i in range(1, LOS[soort] + 1)]


def guh(nrs, w=1, vol=0.5, pitch=1.1):
    return [{"name": f"guhs:guh_ambient{n}", "weight": w, "volume": vol, "pitch": pitch} for n in nrs]


def ev(naam, w=1, vol=1.0, pitch=1.0):
    return {"name": naam, "type": "event", "weight": w, "volume": vol, "pitch": pitch}


SFEER = {
    "papier": f("ritsel", 3, 0.45) + f("omslaan", 1, 0.3) + f("vogel", 1, 0.3) + f("krabbel", 1, 0.2),
    "papiernacht": f("ritsel", 2, 0.28) + f("krabbel", 2, 0.28) + f("krekel", 2, 0.3) + [ev("guhs:vogels.guh_uiltje", 1, 0.3)],
    "inkt": f("inktdrup", 4, 0.5) + f("ritsel", 1, 0.25),
    "dut": f("snurk", 3, 0.35) + f("ritsel", 1, 0.22) + [ev("minecraft:block.azalea_leaves.step", 2, 0.35, 0.8)],
}
STAD_SFEER = f("ritsel", 2, 0.35) + f("omslaan", 2, 0.35) + f("krabbel", 2, 0.3) + f("pers", 2, 0.3) + f("belletje", 1, 0.2) + guh([2, 5, 9, 12], 2, 0.4, 1.15)


def muziek(pad, stroom=True):
    s = {"name": f"guhs:vadsrijk/muziek/{pad}"}
    if stroom:
        s["stream"] = True
    return {"sounds": [s]}


def sounds(d):
    for t_ in GEBIED:
        d[f"vr.geluid.gebied.{t_}"] = muziek(f"gebied/{t_}")
    d["vr.geluid.baas.wolf"] = muziek("baas/wolf")
    d["vr.geluid.baas.wolf_fase"] = muziek("baas/wolf_fase")
    d["vr.geluid.baas.wolf_oma"] = muziek("baas/wolf_oma")
    d["vr.geluid.fanfare.wolf"] = muziek("fanfare/wolf", False)
    for s in STINGERS:
        d[f"vr.geluid.stinger.{s}"] = muziek(f"stinger/{s}", False)
    for b in BEDDEN:
        d[f"vr.geluid.bed.{b}"] = {"sounds": [{"name": f"guhs:vadsrijk/sfeer/bed_{b}"}]}
        d[f"vr.geluid.sfeer.{b}"] = {"sounds": SFEER[b]}
    for n in (1, 2):
        d[f"vr.stad.muziek.{STAD}_{n}"] = muziek(f"stad/{STAD}_{n}")
    d[f"vr.stad.sfeer.{STAD}"] = {"sounds": STAD_SFEER}
    d["vr.z9leven.blad"] = {"sounds": f("ritsel", 1, 0.9)}


def bestanden():
    l = [os.path.join("muziek", "gebied", t_) for t_ in GEBIED] + [os.path.join("muziek", "baas", x) for x in ("wolf", "wolf_fase", "wolf_oma")]
    l += [os.path.join("muziek", "fanfare", "wolf")] + [os.path.join("muziek", "stinger", s) for s in STINGERS]
    l += [os.path.join("muziek", "stad", f"{STAD}_{n}") for n in (1, 2)] + [os.path.join("sfeer", "bed_" + b) for b in BEDDEN]
    l += [os.path.join("sfeer", f"{s}_{i}") for s, n in LOS.items() for i in range(1, n + 1)]
    return l


def controleer():
    mis = [p for p in bestanden() if not os.path.exists(os.path.join(SND, p + ".ogg"))]
    if mis:
        raise SystemExit(f"vadsrijk_z9leven: sounds missing: {mis}")


# ---- texts -------------------------------------------------------------------------------------------------------------------------
T = {}


def t(k, v):
    assert k not in T and "—" not in v and "–" not in v, (k, v)
    T[k] = v


def rij(k, *regels):
    for i, r in enumerate(regels):
        t(f"{k}.{i}", r)


t("vadsrijk.stadsleven.stad." + STAD, "De Boekenlegger")
t("vadsrijk.uritme.stad." + STAD, "De Boekenlegger")
t("vadsrijk.uritme.krant.titel." + STAD, "Het Losse Blaadje")
for _i, _r in enumerate([
        "Blaadje van vandaag is gisteren gedrukt. Morgen staat er wat er vandaag gebeurde. Wij lopen dus voor.",
        "Drukker Zetfout biedt zijn excuses aan voor de fuot in het vorige nummer. Het had 'fotu' moeten zijn.",
        "Voetnoot zoekt een kamer op de begane grond.(1) (1) Liefst helemaal onderaan.",
        "Leeslamp brandt al vierhonderd nachten achter elkaar. Er is taart. Er is licht om de taart te zien.",
        "Gevonden: één komma, op het lint. Wie hem mist, zit waarschijnlijk nog even te wachten.",
        "Iemand heeft op regel twaalf een ezelsoor gevouwen. De ezel is gehoord. Hij heeft het ook gehoord."], 1):
    t(f"vadsrijk.uritme.krant.nieuws.{STAD}.{_i}", _r)

# the reader of De Boekenlegger (stadsleven.Lezers): six stories of four lines, every one stops just before its end
VERHALEN = [
    ["Er was eens een kussen dat wilde leren vliegen.", "Het oefende op de bank. Het oefende op het bed. Het oefende op een oom.",
     "Op een dag blies de wind het zo van de vensterbank.", "En toen vloog het, en toen... eh. Hier houdt de bladzijde op."],
    ["Er was eens een soep die niet gegeten wilde worden.", "Dus ging hij op reis, in een kom, met een lepel als roeispaan.",
     "Hij voer naar een eiland waar niemand ooit trek had.", "Daar stapte hij aan land, en daar stond... nee, dat stukje is zoek."],
    ["Er was eens een guh die zo zacht sliep dat niemand hem hoorde.", "Zijn moeder dacht dat hij weg was. Zijn vader ging op hem zitten.",
     "'Ik lig hier al de hele tijd,' zei de guh.", "'Dan moeten wij nu iets bekennen,' zei zijn vader. En dat was... tja."],
    ["Er was eens een muis met een heel groot geheim.", "Het paste niet in zijn holletje. Het paste net in de schuur.",
     "Elke avond ging hij kijken of het er nog was.", "Tot hij op een avond de deur open deed, en... hij is er netjes afgeknipt."],
    ["Er was eens een wolk die bang was voor hoogte.", "Hij hing zo laag dat hij steeds aan de bomen bleef haken.",
     "De kippen noemden hem 'de mist'. Dat deed hem zeer.", "Maar toen kwam er een berg voorbij, en die zei... ja, wat zei die?"],
    ["Er was eens een taart die honderd jaar wilde worden.", "Iedereen die langskwam zei: 'Dat haal je nooit, jij.'",
     "Na negenennegentig jaar stak er iemand alvast een kaarsje in.", "En precies om middernacht... Wie heeft er aan dit boek gezeten?"],
]
for _i, _v in enumerate(VERHALEN):
    assert len(_v) == 4
    rij(L + f"verhaal.{_i}", *_v)
rij(L + "luister", "Nog een keer! Maar dan met het eind.", "Ik denk dat ze het kussen nu zoeken.", "Misschien is het einde gewoon even plassen.",
    "Ik verzin er zelf wel een eind bij. Er komt kaas in voor.", "Sst. Ik wil horen hoe het niet afloopt.", "Dat was het mooiste halve verhaal dat ik ken.",
    "Nog één hoofdstuk. Nog één. Nog... *gaap*", "Vroeger leefden ze nog lang en zo. Dat was een fijn stukje.")
rij(L + "lezer", "Ik lees voor. Dat kan ik met één oog dicht. Met twee wordt het gokken.", "Ga zitten. Het gaat over iemand. Ik verklap niet wie.",
    "Ik doe alle stemmetjes. De taart vind ik het moeilijkst.", "Wij hebben hier alles: begin, midden, plaatjes. Alleen het einde is even weg.",
    "Wie vooraan zit, mag omslaan. Wie achteraan zit, mag zuchten.")

GROEPEN = {
    "z9_pluk_kruin": "het papiergras op de kruin van de linkerbladzijde", "z9_pluk_vouw": "de oevermunt in de vouw", "z9_pluk_inkt": "de inktbloemen bij de inktpot",
    "z9_pluk_haag": "de rozenbottels bij de doornhaag", "z9_goud_noordwest": "het bladgoud op de kafthoek in het noordwesten",
    "z9_goud_zuidwest": "het bladgoud op de kafthoek in het zuidwesten", "z9_goud_zuidoost": "het bladgoud op de kafthoek in het zuidoosten",
    "z9_vis_brug": "de Zijdebeek bij de derde brug", "z9_vis_lelijk": "het kanaaltje bij de eierschelp", "z9_vis_beek": "de Zijdebeek bij de tweede brug",
    "z9_vis_inkt": "de inktstroom op de rechterbladzijde", "z9_korf_bijenbomen": "de bloemen ten noorden van Guhbins bomen", "z9_korf_kaft": "de bloemen langs de rand van de kaft"}
for _id, _nl in GROEPEN.items():
    t("vadsrijk.ambacht.groep." + _id, _nl)

SIER = {"boekensteun": "Boekensteun", "leeslint": "Leeslint", "kaftgordijn": "Kaftgordijn", "inktpotlamp": "Inktpotlamp"}   # (the blocks and their names: spullen9)
for _id, _nl in SIER.items():
    t("vadsrijk.ambacht.recept.post_z9_" + _id, _nl + " (naar huis)")
ETEN = {"neuzensoep": ("kom", 0xE8A07A, "Neuzensoep"), "honderdjaarpannenkoek": ("pannenkoek", 0xFF9AC0, "Pannenkoek van Honderd Jaar")}
DRANKEN = {"zesuurthee": (0xC8904A, "Thee van Zes Uur", "Thee van Zes Uur")}
for _id, (_s, _k, _nl) in ETEN.items():
    t(f"item.guhs.vr_amb_eten_{_id}", _nl)
    t("vadsrijk.ambacht.recept." + _id, _nl)
for _id, (_k, _nl, _rnl) in DRANKEN.items():
    t(f"item.guhs.vr_amb_drank_{_id}", _nl)
    t("vadsrijk.ambacht.recept." + _id, _rnl)


def _iconen():
    import vadsrijk_t_ambacht as TA
    from vadsrijk_economie import drankje
    for _id, (s, k, _n) in ETEN.items():
        TA._item(f"vr_amb_eten_{_id}", TA.eten(s, TA._hex(k)))
    for _id, (k, *_r) in DRANKEN.items():
        TA._item(f"vr_amb_drank_{_id}", drankje(TA._hex(k)))


def build(h):
    controleer()
    _iconen()
    h.patch_json(os.path.join(A, "sounds.json"), sounds)
    for k, v in T.items():
        h.lang(k, v, v)


def _json(p, d):
    with open(p, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(d, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def _direct():
    controleer()
    _iconen()
    for p, doe in [(os.path.join(A, "sounds.json"), sounds)] + [(os.path.join(A, "lang", taal + ".json"), lambda d: d.update(T)) for taal in ("nl_nl", "en_us")]:
        with open(p, encoding="utf-8") as fh:
            d = json.load(fh)
        doe(d)
        _json(p, d)
    print(f"vadsrijk_z9leven: {len(bestanden())} sound files checked, {len(T)} texts, {len(ETEN) + len(DRANKEN)} icons")


if __name__ == "__main__":
    _direct()
