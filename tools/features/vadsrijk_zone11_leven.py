"""
Zone 11 Het Keizerrijk, slice leven (Java: feature/vadsrijk/zone11/leven, ambacht/Zone11Haken, geluid/GeluidPlan, beestjes/NlBeestjes).

  - sounds.json (add-only): 5 area themes (freed land I-IV + the Schaal), the town tunes (six villages, Stilleveen grey/sung, Grauwhoven),
    8 boss themes with fase + fanfare (field bosses, the raid's quartet, the Keizer) + Camembert melting + the Keizer's phases 2-4, 6 beds +
    their now-and-then sounds, the rhythm sounds, the finale pieces (vr.zone11leven.finale.*), the two discs;
  - data/guhs/jukebox_song/zone11_stilleveen_zingt.json + zone11_goedemorgen_grauwhoven.json (the keepsakes of r1_8 and r3_8 play in a jukebox);
  - texts: the towns, their papers, the gossip roddel.z11.0..9 (SPELEN11 10.4), the rhythm lines (grey / freed, Radio Guh, the Omroep), the
    gathering groups, the ornamental fish of the Schaal, the discs.
The OGGs are committed; make them with (SoundFont GeneralUser GS: GUHS_SF2, see maak_muziek.py)
  python tools/vadsrijk/geluid/keizerrijk.py
  python tools/vadsrijk/geluid/keizerrijk_sfeer.py
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)); own lang prefix vadsrijk.zone11leven.*, never a long dash.
Standalone from the project root:  PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone11_leven.py
"""
import json
import os

A = os.path.join("src", "main", "resources", "assets", "guhs")
D = os.path.join("src", "main", "resources", "data", "guhs")
SND = os.path.join(A, "sounds", "vadsrijk")
L = "vadsrijk.zone11leven."
R = L + "ritme."

GEBIED = ["keizerrijk_akkers", "keizerrijk_gordel", "keizerrijk_stad", "keizerrijk_trap", "keizerrijk_schaal"]
BAZEN = ["kudde", "grote_pomp", "stempelkolos", "vingerwacht", "camembert", "mascarpone", "pecorino", "keizer"]
LOSSE_BAZEN = ["camembert_gesmolten", "keizer_oog", "keizer_maag", "keizer_pootje"]
BEDDEN = ["keizer_grauw", "keizer_pompen", "keizer_omroep", "keizer_spinnen", "keizer_hapert", "keizer_kelder"]
DORPEN = ["zuchtdorp", "grauwbroek", "stilleveen", "mageroord", "holle_hoeve", "kruimelkuil"]
FINALE = ["gave", "bloeiwegen", "aftiteling", "na"]
LOS = {"zucht": 3, "slurp": 2, "malen": 2, "tsjoek": 2, "toeter": 2, "omroep": 3, "spin": 2, "stempel": 2, "lampbel": 2, "luik": 2}
SCHIJVEN = {"zone11_stilleveen_zingt": ("vr.zone11leven.schijf.stilleveen", "stilleveen_zingt", 80.2, "Muzikant Strijk en Stilleveen - Stilleveen zingt"),
            "zone11_goedemorgen_grauwhoven": ("vr.zone11leven.schijf.grauwhoven", "goedemorgen_grauwhoven", 85.5,
                                              "Toetermeester Halloumi - Goedemorgen Grauwhoven")}


def f(soort, w=1, vol=1.0, pitch=1.0, n=None):
    return [{"name": f"guhs:vadsrijk/sfeer/{soort}_{i}", "weight": w, "volume": vol, "pitch": pitch} for i in range(1, (n or LOS[soort]) + 1)]


def ev(naam, w=1, vol=1.0, pitch=1.0):
    return {"name": naam, "type": "event", "weight": w, "volume": vol, "pitch": pitch}


def guh(nrs, w=1, vol=0.5, pitch=1.1):
    return [{"name": f"guhs:guh_ambient{n}", "weight": w, "volume": vol, "pitch": pitch} for n in nrs]


# the now-and-then sounds per bed
SFEER = {
    "keizer_grauw": f("zucht", 3, 0.35) + f("slurp", 2, 0.3) + f("malen", 1, 0.3),
    "keizer_pompen": f("tsjoek", 3, 0.35) + f("slurp", 2, 0.3),
    "keizer_omroep": f("omroep", 2, 0.3) + f("toeter", 2, 0.3) + f("stempel", 2, 0.3),
    "keizer_spinnen": f("spin", 3, 0.35) + f("malen", 1, 0.3),
    "keizer_hapert": f("spin", 1, 0.25) + [ev("minecraft:entity.parrot.ambient", 2, 0.15, 1.4)],
    "keizer_kelder": f("lampbel", 3, 0.35) + guh([2, 5, 9], 1, 0.25, 1.0),
}
DORP_SFEER = guh([1, 3, 6, 8, 11], 2, 0.4, 1.1) + f("lampbel", 1, 0.3) + [ev("minecraft:entity.chicken.ambient", 1, 0.3, 1.2)]
STAD_SFEER = guh([2, 4, 7, 10], 2, 0.4, 1.05) + f("stempel", 2, 0.35) + f("toeter", 1, 0.25)


def muziek(pad, stroom=True):
    s = {"name": f"guhs:vadsrijk/muziek/{pad}"}
    if stroom:
        s["stream"] = True
    return {"sounds": [s]}


def steden():
    """town id -> (tune 1, tune 2, its sfeer)."""
    s = {}
    for d in DORPEN:
        if d != "stilleveen":
            s["zone11_" + d] = ("stad/zone11_" + d + "_1", "stad/zone11_dorpsfeest", DORP_SFEER)
    s["zone11_stilleveen"] = ("stad/zone11_stilleveen_stil", "stad/zone11_dorpsfeest", DORP_SFEER)
    s["zone11_stilleveen_zingt"] = ("stad/zone11_stilleveen_zingt_1", "stad/zone11_dorpsfeest", DORP_SFEER)
    s["zone11_wachtrijplein"] = ("stad/zone11_wachtrijplein_1", "stad/zone11_wachtrijplein_2", STAD_SFEER)
    return s


def sounds(d):
    for t_ in GEBIED:
        d[f"vr.geluid.gebied.{t_}"] = muziek(f"gebied/{t_}")
    for b in BAZEN:
        d[f"vr.geluid.baas.{b}"] = muziek(f"baas/{b}")
        d[f"vr.geluid.baas.{b}_fase"] = muziek(f"baas/{b}_fase")
        d[f"vr.geluid.fanfare.{b}"] = muziek(f"fanfare/{b}", False)
    for b in LOSSE_BAZEN:
        d[f"vr.geluid.baas.{b}"] = muziek(f"baas/{b}")
    for b in BEDDEN:
        d[f"vr.geluid.bed.{b}"] = {"sounds": [{"name": f"guhs:vadsrijk/sfeer/bed_{b}"}]}
        d[f"vr.geluid.sfeer.{b}"] = {"sounds": SFEER[b]}
    for stad, (een, twee, sf) in steden().items():
        d[f"vr.stad.muziek.{stad}_1"] = muziek(een)
        d[f"vr.stad.muziek.{stad}_2"] = muziek(twee)
        d[f"vr.stad.sfeer.{stad}"] = {"sounds": sf}
    d["vr.zone11leven.luik"] = {"sounds": f("luik", 1, 0.9)}
    d["vr.zone11leven.zucht"] = {"sounds": f("zucht", 1, 0.7)}
    d["vr.zone11leven.soepbel"] = {"sounds": [{"name": "guhs:vadsrijk/sfeer/soepbel_1", "volume": 0.9, "pitch": 1.1}]}
    d["vr.zone11leven.slurp"] = {"sounds": f("slurp", 1, 0.8)}
    d["vr.zone11leven.omroep"] = {"sounds": f("omroep", 1, 0.8)}
    d["vr.zone11leven.radio"] = muziek("zone11/radio", False)
    for f_ in FINALE:
        d[f"vr.zone11leven.finale.{f_}"] = muziek(f"finale/zone11_{f_}")
    for _lied, (ev_, bestand, _s, _n) in SCHIJVEN.items():
        d[ev_] = muziek(f"schijf/{bestand}")


def bestanden():
    l = [os.path.join("muziek", "gebied", t_) for t_ in GEBIED]
    for b in BAZEN:
        l += [os.path.join("muziek", "baas", b), os.path.join("muziek", "baas", b + "_fase"), os.path.join("muziek", "fanfare", b)]
    l += [os.path.join("muziek", "baas", b) for b in LOSSE_BAZEN]
    for een, twee, _sf in steden().values():
        l += [os.path.join("muziek", *een.split("/")), os.path.join("muziek", *twee.split("/"))]
    l += [os.path.join("muziek", "finale", "zone11_" + f_) for f_ in FINALE] + [os.path.join("muziek", "zone11", "radio")]
    l += [os.path.join("muziek", "schijf", v[1]) for v in SCHIJVEN.values()]
    l += [os.path.join("sfeer", "bed_" + b) for b in BEDDEN] + [os.path.join("sfeer", f"{s}_{i}") for s, n in LOS.items() for i in range(1, n + 1)]
    l += [os.path.join("sfeer", "soepbel_1")]
    return sorted(set(l))


def controleer():
    mis = [p for p in bestanden() if not os.path.exists(os.path.join(SND, p + ".ogg"))]
    if mis:
        raise SystemExit(f"vadsrijk_zone11_leven: sounds missing: {mis}")


def jukebox(lied):
    ev_, _b, sec, _n = SCHIJVEN[lied]
    return {"sound_event": "guhs:" + ev_, "description": {"translate": f"jukebox_song.guhs.{lied}"}, "length_in_seconds": sec, "comparator_output": 10}


# ---- texts -------------------------------------------------------------------------------------------------------------------------
T = {}


def t(k, v):
    assert k not in T and "—" not in v and "–" not in v, (k, v)
    T[k] = v


def rij(k, *regels, start=0):
    for i, r in enumerate(regels, start):
        t(f"{k}.{i}", r)


NAMEN = {"zone11_zuchtdorp": "Zuchtdorp", "zone11_grauwbroek": "Grauwbroek", "zone11_stilleveen": "Stilleveen", "zone11_mageroord": "Mageroord",
         "zone11_holle_hoeve": "Holle Hoeve", "zone11_kruimelkuil": "Kruimelkuil", "zone11_wachtrijplein": "Grauwhoven"}
for _id, _nl in NAMEN.items():
    t("vadsrijk.stadsleven.stad." + _id, _nl)
t("vadsrijk.uritme.stad.zone11_zuchtdorp", "Zuchtdorp")
t("vadsrijk.uritme.stad.zone11_wachtrijplein", "Grauwhoven")
t("vadsrijk.uritme.krant.titel.zone11_zuchtdorp", "Het Zuchtje")
t("vadsrijk.uritme.krant.titel.zone11_wachtrijplein", "Het Volgende Nummer")
rij("vadsrijk.uritme.krant.nieuws.zone11_zuchtdorp",
    "Opa Zucht heeft vannacht niet gezucht. De dokter is gebeld. Opa Zucht zegt dat hij gewoon sliep.",
    "Gevonden bij de pomp: een lepel. Eigenaar wordt verzocht zich te melden met soep.",
    "Edammer heeft de rij bij de pomp geteld. Het waren er elf. Daarna telde hij zichzelf erbij. Twaalf. Hij is tevreden.",
    "De luiken van Zuchtdorp gaan voortaan om zeven uur open. Wie eerder wakker is, mag alvast naar buiten kijken.",
    "Kelderkramer Lontje verkoopt deze week lampjes. Twee voor de prijs van een, als je ze zelf aansteekt.",
    "Weerbericht: grauw, met kans op kleur. De redactie houdt u op de hoogte.",
    start=1)
rij("vadsrijk.uritme.krant.nieuws.zone11_wachtrijplein",
    "Het loket is vandaag open van negen tot negen over negen. Neem een nummertje. Neem er twee, voor de zekerheid.",
    "Gevonden op het plein: formulier B-12, half ingevuld. Wie de andere helft heeft, mag het afmaken.",
    "De toeters zijn gestemd. Ze spelen nu precies even vals als vroeger, maar dan bewust.",
    "Moeder Kwast heeft een muur geverfd. Niemand weet welke kleur het is. Iedereen vindt hem mooi.",
    "Een klerk heeft GOED ZO gestempeld op zijn eigen hand. Hij is er erg blij mee.",
    "Mededeling: de rij is korter geworden. Niemand weet waarom. Mensen gaan er speciaal voor in de rij staan.",
    start=1)
# SPELEN11 10.4 (1-8 literally; 9 and 10 without spoilers of hq12 / hq17: walkers in freed land I may not be that far yet)
rij("vadsrijk.stadsleven.roddel.z11",
    "Opa Zucht heeft zevenhonderd zuchten opgespaard. Hij zegt dat hij ze ooit voor iets moois gebruikt. Hij is negentig. Hij moet opschieten.",
    "In Grauwhoven heb je een formulier nodig om een formulier aan te vragen. Mijn tante heeft het geprobeerd. Ze staat er nog.",
    "De Grijpers hebben ooit bijna een zwevende stad gegrepen. Bijna. Hij zweefde net te hoog.",
    "Ze zeggen dat de grauwe kam achter de burcht ademt. Mijn kind zegt het. Mijn kind zegt ook dat de maan een oog is. ...O.",
    "Edammer heeft pannenkoeken gebakken. Hij heeft ze geteld. Elf. Toen waren het er nul.",
    "Moeder Kwast heeft het rood van de bakkerij in een potje bewaard. Veertig jaar. Ze opende het en het rook nog naar brood.",
    "De Keizer heeft lange armen, zeggen ze. Ik heb ze nooit gezien. Ik heb alleen een staart gezien. Een heel lange.",
    "Er zou een Mika zijn die alle brieven van de kinderen bewaard heeft. In een tas. Hij durfde ze niet weg te gooien. Dat vind ik nou lief.",
    "Muzikant Strijk speelt al twintig jaar zonder snaren. Iedereen klapt. Ik ook. Ik weet niet eens wat ik hoorde.",
    "Sinds het weer kleurt, zingen de kippen. Ze kunnen het niet. Ze doen het toch. Wij ook.")
# the rhythm (Z11Ritme)
t(R + "ochtend_grauw", "Zeven uur. De rij bij de pomp begint. Edammer telt: \"Een... twee... drie...\"")
t(R + "ochtend_vrij", "Zeven uur. De luiken gaan open. Iemand roept over het plein: \"Wie wil er nog?\"")
t(R + "middag_grauw", "Twaalf uur. Afgifte. De pomp zucht en slurpt. Niemand zegt iets.")
t(R + "middag_vrij", "Twaalf uur. Soep op het plein! Er wordt geschept, er wordt gemorst, er wordt gelachen.")
t(R + "middag_vrij_stilleveen", "Twaalf uur. Lange tafels op het plein van Stilleveen. Soep voor iedereen, en nog een keer.")
t(R + "polonaise", "Twaalf uur: de Wachtrijpolonaise! Mevrouw Volgende voorop, en heel Grauwhoven in een lange rij achter haar aan.")
t(R + "zingt", "Muzikant Strijk zet zijn viool aan zijn kin. Er zitten snaren op, van kraaienliedjes. Stilleveen zingt mee.")
t(R + "avond_grauw", "Acht uur. Iedereen naar binnen. In elke kelder brandt een lampje. Eentje.")
t(R + "avond_vrij", "Acht uur. Vanavond is het dorpsfeest in %s. Er speelt een accordeon. Ga maar kijken.")
t(R + "radio", "Piep. Goedemorgen Grauwhoven! Hier is Radio Guh, met het verzoekje van vandaag.")
rij(R + "radio.liedje", "Het eerste verzoekje: het liedje van Muzikant Mo. Voor iedereen die vroeger in de rij stond. Dus voor iedereen.",
    "Een liedje voor de bakker, van de bakker. Hij wilde het zelf horen. Piep.",
    "Een liedje voor Moeder Kwast, omdat haar muur van gisteren nog steeds mooi is.")
rij(R + "radio.groet", "Een groet van Mevrouw Volgende aan iedereen die achter haar stond. Ze zegt: jullie mogen nu voor.",
    "Een groet van een klerk aan zijn stempel. Hij zegt: GOED ZO.",
    "Een groet aan de toeters. Ze doen hun best. Piep.")
rij(R + "radio.recept", "Het recept van vandaag: soep. Neem een pan. Doe er alles in. Deel het uit. Klaar.",
    "Het recept van vandaag: pannenkoeken. Bak er elf. Tel ze niet.",
    "Het recept van vandaag: een koekje. Geef het weg. Dat was het hele recept.")
rij(R + "radio.mop", "De mop van vandaag: hoeveel klerken heb je nodig om een lamp in te draaien? Drie formulieren en een stempel. Piep piep.",
    "De mop van vandaag: waarom stond de guh in de rij? Hij was vergeten waarvoor. Het was een bankje.",
    "De mop van vandaag: wat zegt een pomp tegen een pomp? Niks meer. Ze zijn eindelijk stil.")
rij(R + "radio.slaapliedje", "Een slaapliedje voor wie de hele nacht in de rij stond. Ga maar slapen. De rij loopt niet weg.",
    "Een slaapliedje voor de Hongertrappen. Duizend treden. Tel ze maar, dan slaap je zo.",
    "Een slaapliedje, zachtjes. Zelfs de toeters fluisteren. Piep.")
rij(R + "omroep",
    "De Omroep: \"Wachten is goed voor u.\"",
    "De Omroep: \"Het loket is gesloten. Het loket was nooit open.\"",
    "De Omroep: \"Mager is mooi. Mooi is mager. Volgende.\"",
    "De Omroep: \"Uw verzoek is ontvangen. Uw verzoek wordt niet behandeld.\"",
    "De Omroep: \"Er is genoeg. Genoeg is genoeg. Welgenoeg.\"",
    "De Omroep: \"Blijf in de rij. De rij is er voor u.\"",
    "De Omroep: \"Het is nu. Het blijft nu.\"",
    "De Omroep: \"Kleur is niet toegestaan. Bedankt voor uw begrip.\"")
# the gathering groups (Zone11Haken)
GROEPEN = {
    "zone11_pluk_wortels": "de grauwe wortels op de akkers van Holle Hoeve", "zone11_pluk_pluis": "het pluis bij De Pluismolen",
    "zone11_hout_bleek": "de kale bleke bomen bij Zuchtdorp", "zone11_mijn_schroot_1": "het schroot en de oude stoeptegels bij de loodsen (zuid)",
    "zone11_mijn_schroot_2": "het schroot en de oude stoeptegels bij de loodsen (west)", "zone11_mijn_schroot_3": "het schroot en de oude stoeptegels bij de loodsen (oost)",
    "zone11_mijn_kammen": "het grauwe kristal aan de voet van De Grauwe Kammen", "zone11_mijn_treden_1": "de losse oude treden van De Hongertrappen (zuid)",
    "zone11_mijn_treden_2": "de losse oude treden van De Hongertrappen (west)", "zone11_mijn_treden_3": "de losse oude treden van De Hongertrappen (noord)",
    "zone11_vis_uitmond": "het water rond de smokkelsteiger van De Uitmond", "zone11_vis_sloot": "de sloot van Grauwbroek",
    "zone11_korf_boomgaard": "de bloeiende boomgaard van Kruimelkuil"}
for _id, _nl in GROEPEN.items():
    t("vadsrijk.ambacht.groep." + _id, _nl)
# the full Schaal (after the finale)
t(L + "schaal.leeg", "De Schaal is leeg. Hier vang je niets. Nog niet.")
t(L + "schaal.te_laag", "Voor de volle Schaal heb je Vissen %s nodig.")
t(L + "schaal.werp", "Je werpt je lijn uit over de volle Schaal. Roze rimpels...")
t(L + "schaal.vangst", "Beet! Een schaalvisje. Het is alleen om naar te kijken.")
t(L + "schaalvisje", "Schaalvisje")
t(L + "schaalvisje.lore", "Gevangen in de volle Schaal. Alleen om naar te kijken.")
for _lied, (_e, _b, _s, _naam) in SCHIJVEN.items():
    t(f"jukebox_song.guhs.{_lied}", _naam)


def build(h):
    controleer()
    h.patch_json(os.path.join(A, "sounds.json"), sounds)
    for lied in SCHIJVEN:
        h.w(os.path.join(D, "jukebox_song", lied + ".json"), jukebox(lied))
    for k, v in T.items():
        h.lang(k, v, v)


def _json(p, d):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(d, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def _direct():
    controleer()
    for p, doe in [(os.path.join(A, "sounds.json"), sounds)] + [(os.path.join(A, "lang", taal + ".json"), lambda d: d.update(T)) for taal in ("nl_nl", "en_us")]:
        with open(p, encoding="utf-8") as fh:
            d = json.load(fh)
        doe(d)
        _json(p, d)
    for lied in SCHIJVEN:
        _json(os.path.join(D, "jukebox_song", lied + ".json"), jukebox(lied))
    print(f"vadsrijk_zone11_leven: {len(bestanden())} sound files checked, {len(T)} texts, jukebox songs {list(SCHIJVEN)}")


if __name__ == "__main__":
    _direct()
