"""
Zone 10 De Holle Berg, slice leven (Java: feature/vadsrijk/zone10/leven, ambacht/Zone10Haken, geluid/GeluidPlan, beestjes/NlBeestjes).

  - sounds.json (add-only): 6 area themes (Het Vergeten Rijk + its real tune, the Kathedraal + warm, the Pers, De Diepe Mijn), 4 town tunes
    (Onderdak, the choir of Dieptal), 9 boss themes with fase + fanfare (+ Drukduim's soft third phase), 6 beds + their now-and-then
    sounds, the towns' sounds, the rhythm sounds (lantern chains, soup bell, mine bell, knitting needles) and the disc "Slaap maar, berg";
  - data/guhs/jukebox_song/zone10_slaap_maar_berg.json (the keepsake of hq06 plays in a jukebox: Z10LevenRegistry);
  - texts: the towns, their newspapers, the gossip roddel.z10.0..9 (SPELEN10 10.4), the rhythm lines, the gathering groups, the disc.
The OGGs are committed; make them with (SoundFont GeneralUser GS: GUHS_SF2, see maak_muziek.py)
  python tools/vadsrijk/geluid/holleberg.py
  python tools/vadsrijk/geluid/holleberg_sfeer.py
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)); own lang prefix vadsrijk.zone10leven.*, never a long dash.
Standalone from the project root:  PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone10_leven.py
"""
import json
import os

A = os.path.join("src", "main", "resources", "assets", "guhs")
D = os.path.join("src", "main", "resources", "data", "guhs")
SND = os.path.join(A, "sounds", "vadsrijk")
L = "vadsrijk.zone10leven."
ONDERDAK, DIEPTAL, STEIGER = "zone10_onderdak", "zone10_dorp_dieptal", "zone10_steiger"

GEBIED = ["holleberg_vergeten", "holleberg_vergeten_wijs", "holleberg_kathedraal", "holleberg_kathedraal_warm", "holleberg_pers", "holleberg_diepe_mijn"]
BAZEN = ["boorworm", "kristalreus", "bergeshart", "knipperlicht", "stutreus", "diepste_gat", "knarsbeen", "kwark", "drukduim"]
BEDDEN = ["glimgrot", "mijn", "rijk", "kristal", "pers", "grauw"]
# one-shots of holleberg_sfeer.py (druppel_1..3: the existing drips) + the ones other slices made before
LOS = {"druppel": 3, "glasbel": 3, "houweel": 3, "lorrie": 2, "steen": 2, "zoem": 2, "stoom": 2, "boem": 2, "ketting": 2, "brei": 3, "soepbel": 1,
       "mijnbel": 1}
SCHIJF = "zone10_slaap_maar_berg"
SCHIJF_LENGTE = 105.4   # seconds (holleberg.py: schijf/slaap_maar_berg)


def f(soort, w=1, vol=1.0, pitch=1.0):
    return [{"name": f"guhs:vadsrijk/sfeer/{soort}_{i}", "weight": w, "volume": vol, "pitch": pitch} for i in range(1, LOS[soort] + 1)]


def ev(naam, w=1, vol=1.0, pitch=1.0):
    return {"name": naam, "type": "event", "weight": w, "volume": vol, "pitch": pitch}


def guh(nrs, w=1, vol=0.5, pitch=1.1):
    return [{"name": f"guhs:guh_ambient{n}", "weight": w, "volume": vol, "pitch": pitch} for n in nrs]


# the now-and-then sounds per bed: warm in the west, greyer to the east
SFEER = {
    "glimgrot": f("druppel", 3, 0.45) + f("glasbel", 3, 0.35) + [ev("minecraft:entity.bat.ambient", 1, 0.15, 1.4)],
    "mijn": f("houweel", 3, 0.3) + f("lorrie", 2, 0.25) + f("druppel", 2, 0.3) + f("steen", 1, 0.25),
    "rijk": f("druppel", 3, 0.3, 0.8) + f("steen", 2, 0.3, 0.8),
    "kristal": f("zoem", 3, 0.35) + f("glasbel", 2, 0.3, 0.8) + [ev("minecraft:block.lava.pop", 1, 0.2, 0.8)],
    "pers": f("boem", 3, 0.35) + f("stoom", 2, 0.3) + f("ketting", 1, 0.25),
    "grauw": f("steen", 2, 0.2, 0.7) + f("druppel", 1, 0.15, 0.7),
}
STAD_SFEER = {
    ONDERDAK: f("brei", 3, 0.4) + f("ketting", 1, 0.2) + guh([2, 5, 9, 12], 2, 0.4, 1.1) + [ev("minecraft:block.campfire.crackle", 2, 0.5)],
    DIEPTAL: f("houweel", 3, 0.35) + f("lorrie", 2, 0.3) + guh([3, 7, 10], 2, 0.4, 1.0) + [ev("minecraft:block.anvil.land", 1, 0.12, 1.6)],
}


def muziek(pad, stroom=True):
    s = {"name": f"guhs:vadsrijk/muziek/{pad}"}
    if stroom:
        s["stream"] = True
    return {"sounds": [s]}


def sounds(d):
    for t_ in GEBIED:
        d[f"vr.geluid.gebied.{t_}"] = muziek(f"gebied/{t_}")
    for b in BAZEN:
        d[f"vr.geluid.baas.{b}"] = muziek(f"baas/{b}")
        d[f"vr.geluid.baas.{b}_fase"] = muziek(f"baas/{b}_fase")
        d[f"vr.geluid.fanfare.{b}"] = muziek(f"fanfare/{b}", False)
    d["vr.geluid.baas.drukduim_zacht"] = muziek("baas/drukduim_zacht")
    for b in BEDDEN:
        d[f"vr.geluid.bed.{b}"] = {"sounds": [{"name": f"guhs:vadsrijk/sfeer/bed_{b}"}]}
        d[f"vr.geluid.sfeer.{b}"] = {"sounds": SFEER[b]}
    for stad in (ONDERDAK, DIEPTAL):
        for n in (1, 2):
            d[f"vr.stad.muziek.{stad}_{n}"] = muziek(f"stad/{stad}_{n}")
        d[f"vr.stad.sfeer.{stad}"] = {"sounds": STAD_SFEER[stad]}
    d["vr.zone10leven.ratel"] = {"sounds": f("ketting", 1, 1.0)}
    d["vr.zone10leven.soepbel"] = {"sounds": f("soepbel", 1, 1.0)}
    d["vr.zone10leven.mijnbel"] = {"sounds": f("mijnbel", 1, 1.0)}
    d["vr.zone10leven.brei"] = {"sounds": f("brei", 1, 0.8)}
    d["vr.zone10leven.schijf"] = {"sounds": [{"name": "guhs:vadsrijk/muziek/schijf/slaap_maar_berg", "stream": True}]}


def bestanden():
    l = [os.path.join("muziek", "gebied", t_) for t_ in GEBIED]
    for b in BAZEN:
        l += [os.path.join("muziek", "baas", b), os.path.join("muziek", "baas", b + "_fase"), os.path.join("muziek", "fanfare", b)]
    l += [os.path.join("muziek", "baas", "drukduim_zacht"), os.path.join("muziek", "schijf", "slaap_maar_berg")]
    l += [os.path.join("muziek", "stad", f"{s}_{n}") for s in (ONDERDAK, DIEPTAL) for n in (1, 2)] + [os.path.join("sfeer", "bed_" + b) for b in BEDDEN]
    l += [os.path.join("sfeer", f"{s}_{i}") for s, n in LOS.items() for i in range(1, n + 1)]
    return l


def controleer():
    mis = [p for p in bestanden() if not os.path.exists(os.path.join(SND, p + ".ogg"))]
    if mis:
        raise SystemExit(f"vadsrijk_zone10_leven: sounds missing: {mis}")


def jukebox():
    return {"sound_event": "guhs:vr.zone10leven.schijf", "description": {"translate": f"jukebox_song.guhs.{SCHIJF}"},
            "length_in_seconds": SCHIJF_LENGTE, "comparator_output": 9}


# ---- texts -------------------------------------------------------------------------------------------------------------------------
T = {}


def t(k, v):
    assert k not in T and "—" not in v and "–" not in v, (k, v)
    T[k] = v


def rij(k, *regels, start=0):
    for i, r in enumerate(regels, start):
        t(f"{k}.{i}", r)


t("vadsrijk.stadsleven.stad." + ONDERDAK, "Onderdak")
t("vadsrijk.stadsleven.stad." + DIEPTAL, "Dieptal")
t("vadsrijk.stadsleven.stad." + STEIGER, "De Duistere Steiger")
t("vadsrijk.uritme.stad." + ONDERDAK, "Onderdak")
t("vadsrijk.uritme.stad." + DIEPTAL, "Dieptal")
t("vadsrijk.uritme.krant.titel." + ONDERDAK, "Het Kiertje")
t("vadsrijk.uritme.krant.titel." + DIEPTAL, "De Ploegwissel")
rij("vadsrijk.uritme.krant.nieuws." + ONDERDAK,
    "Knus heeft gisteren negen sokken gebreid. Er zijn vier voeten bij gekomen. Het klopt dus bijna.",
    "Kolenpan meldt: de soep van vandaag is de soep van gisteren, maar dan warmer. Dat telt als nieuw.",
    "De lantaarnkettingen zijn gesmeerd. Ze ratelen nu zachter. Dichtbij wordt er niet meer wakker van. Dat was de bedoeling niet.",
    "Gevonden in De Vluchthoek: een want. Eigenaar wordt verzocht zich te melden met de andere want.",
    "Bertrand heeft weer buiten geslapen. Hij zegt dat de berg 's nachts zacht snurkt. De redactie heeft niet geluisterd.",
    "Het verzet zoekt breiers. Ervaring is niet nodig. Twee handen wel. Eén mag ook, dan duurt het langer.",
    start=1)
rij("vadsrijk.uritme.krant.nieuws." + DIEPTAL,
    "Ploeg drie heeft vandaag een kristal gevonden in de vorm van een soepkom. Er is meteen soep in gedaan.",
    "Remmeloos is weer met de lorrie om De Put gereden. Hij zegt dat hij remde. De lorrie zegt niks.",
    "De mijnbel is gepoetst. Hij klinkt nu precies hetzelfde, maar dan glimmender.",
    "Het koor zoekt een tenor. De vorige zingt nu in Schacht zeven. Alleen.",
    "Mozzarel kijkt sinds dinsdag naar een andere muur. Niemand weet waarom. De oude muur voelt zich vergeten.",
    "Gelukssteentjes horen in De Gelukswand, niet in je soep. Dat geldt ook voor ploeg twee.",
    start=1)
rij("vadsrijk.stadsleven.roddel.z10",
    "Ze zeggen dat de Duim nog nooit gezeten heeft. Nooit. Ook niet op de wc. Ik vraag me af hoe dat dan gaat.",
    "Knus heeft ooit een trui gebreid voor een berg. Hij past niet. De berg zegt niks.",
    "In Schacht dertien woont een kat met een kroon. Zegt mijn opa. Mijn opa is negentig en heeft een kier gezien.",
    "Duister is mooi, zeggen ze. Niemand heeft haar ooit gezien. Dat is een sterk verhaal.",
    "De vleermuizen hebben mijn sokken. Allebei. Ze dragen ze als slaapzak. Ik heb het ze gegund.",
    "Die Mika, Mozzarel, kijkt altijd naar muren. Ik heb gekeken waarnaar. Het is gewoon een muur.",
    "Elk jaar is de berg een duim lager. Echt. Ik heb een streepje op de deur gezet. Ik was het zelf, die kromp.",
    "Er zit een wachter in de berg die al negenhonderd jaar wacht. Op wat? Op soep, blijkbaar.",
    "De Pers doet boem-boem. Als hij één keer niet boem doet, gaan we allemaal tegelijk wakker liggen.",
    "Ik hoorde dat de Duim sokken aan heeft. Over zijn duimen. Ik dacht eerst dat het oorlog was. Het was mode.")
# the rhythm of Onderdak and Dieptal (Z10Ritme)
t(L + "ritme.lampen_op", "De lantaarnkettingen ratelen omhoog. Het wordt licht in Onderdak. Dichtbij gaapt.")
t(L + "ritme.soep", "De soepbel! Kolenpan: \"Wie wil er nog?\"")
t(L + "ritme.soep_ik", "Heel Onderdak: \"IK!\"")
t(L + "ritme.breiuur", "Breiuur. Knus leest de namen voor van wie er vandaag binnenkwam: %s. Welkom. Pak een bol wol.")
t(L + "ritme.breiuur_niemand", "Breiuur. Knus wil de namen voorlezen van wie er vandaag binnenkwam. Er kwam niemand. Ze breit een extra sok, voor de zekerheid.")
t(L + "ritme.lampen_neer", "De kettingen zakken, de lantaarns gaan omlaag. Bertrand gaat buiten liggen.")
rij(L + "ritme.ploegwissel",
    "Ploegwissel! Het koor: \"Eén, twee, hak! Eén, twee, soep!\"",
    "Ploegwissel! Het koor zingt de nieuwe ploeg naar binnen. \"Eén, twee, hak!\"",
    "De mijnbel! \"Eén, twee, soep!\" De oude ploeg rent alvast naar de ketel.",
    "Ploegwissel. Het koor zingt. Mozzarel kijkt naar een muur. Alles is zoals het hoort.")
GROEPEN = {
    "zone10_pluk_steenwortel": "de steenwortels op terras 46 van Dieptal", "zone10_pluk_glimzwam": "de glimzwammen in Het Zwammenwoud",
    "zone10_pluk_gloeimos_1": "het gloeimos op de zuidrand van de Kathedraal", "zone10_pluk_gloeimos_2": "het gloeimos op de oostrand van de Kathedraal",
    "zone10_pluk_gloeimos_3": "het gloeimos op de westrand van de Kathedraal", "zone10_pluk_gloeimos_4": "het gloeimos bij de noordrand van de Kathedraal",
    "zone10_mijn_kristal": "de kristaladers in de terraswanden van Dieptal", "zone10_mijn_glimerts": "het glimerts in galerij 2-3",
    "zone10_mijn_zingend": "het zingend erts in de oude schachten bij Schacht 13", "zone10_hout_zwamhout": "het zwamhout in Het Zwammenwoud",
    "zone10_vis_eiland": "het water rond het Vleermuizeneiland", "zone10_vis_woud": "het meer bij Het Zwammenwoud",
    "zone10_vis_waterval": "het water onder de waterval", "zone10_korf_voet": "de bloemen aan de voet van de berg"}
for _id, _nl in GROEPEN.items():
    t("vadsrijk.ambacht.groep." + _id, _nl)
t(f"jukebox_song.guhs.{SCHIJF}", "Het Koor van Dieptal - Slaap maar, berg")


def build(h):
    controleer()
    h.patch_json(os.path.join(A, "sounds.json"), sounds)
    h.w(os.path.join(D, "jukebox_song", SCHIJF + ".json"), jukebox())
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
    _json(os.path.join(D, "jukebox_song", SCHIJF + ".json"), jukebox())
    print(f"vadsrijk_zone10_leven: {len(bestanden())} sound files checked, {len(T)} texts, jukebox song {SCHIJF}")


if __name__ == "__main__":
    _direct()
