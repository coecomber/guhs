"""
Zone 11 Het Keizerrijk, slice finale (Java: feature/vadsrijk/zone11/finale + rijdier/VahoegjeGroei): the solo finale in a copy of the Lege
Schaal, De Grauwe Keizer-Mika (model A "de hongerige kater", ronde 13), the scenes after the koek and the wings, the kitten on Knuffelkamp,
Vahoegje's end form (A + B Avondroze), the credits and the Bloeiwegen, and all texts of vadsrijk.zone11finale.*.

Models and textures come packed from tools/features/z11finale/ (maak_bron.py there: from the approved concept models of
renders-keizerrijk/_bron/wezens, turned to GeckoLib's order once); the animations are made here (geckodraai.anims for bones whose rest turn is
about more than one axis). The grown Vahoegje REPLACES the mount model vr_eco_vahoegje of vadsrijk_vahoegje_rijdier.py (this module runs after
it in FEATURES); its B look is the coat vr_eco_vahoegje_avondroze_vahoegje with its own model (rijdier.Uiterlijk.eigenModel), one animation file.
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)), never a long dash. PL/finale.json: this slice's own places (none yet: the head's anchor
zone11_keizer_kop is land4's, the kitten's spot zone11_katje is a request to Knuffelkamp's places).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_zone11_finale.py
"""
import json
import os
import shutil
import sys

try:
    from features import vadsrijk_wezens as vw
except ImportError:                                   # (run as a script from the project root)
    sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
    from features import vadsrijk_wezens as vw
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "vadsrijk"))
import geckodraai  # noqa: E402

BRON = os.path.join(os.path.dirname(os.path.abspath(__file__)), "z11finale")
PL = os.path.join("src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "finale.json")
T = "vadsrijk.zone11finale."
#: source -> (asset id, glowmasks copied along)
MODELLEN = {
    "keizer": "vr_zone11_finale_keizer",
    "keizer_open": "vr_zone11_finale_keizer_open",
    "katje": "vr_zone11_finale_katje",
    "vahoegje": "vr_eco_vahoegje",
    "vahoegje_avondroze": "vr_eco_vahoegje_avondroze_vahoegje",
}
MASKERS = {"keizer_ogen": "vr_zone11_finale_keizer_ogen", "keizer_oog": "vr_zone11_finale_keizer_oog"}
AFTITELING_REGELS = 46   # Java: Z11FinaleScenes.AFTITELING_REGELS


# =====================================================================================================================
# animations
# =====================================================================================================================
def kf(pairs):
    return {f"{t:g}": [round(float(v), 3) for v in val] for t, val in pairs}


def anim(lengte, bones, loop=True):
    return {"loop": loop if loop != "hold" else "hold_on_last_frame", "animation_length": lengte, "bones": bones}


def golf(lengte, a, b, n=4):
    """A smooth loop a -> b -> a in n steps."""
    import math
    l = []
    for i in range(n + 1):
        f = (1 - math.cos(2 * math.pi * i / n)) / 2
        l.append((lengte * i / n, [a[k] + (b[k] - a[k]) * f for k in range(3)]))
    return kf(l)


def anims_keizer():
    adem = lambda L, s: {"body": {"scale": golf(L, (1, 1, 1), (1 + s, 1 + s * 0.6, 1 + s))}, "hoofd": {"rotation": golf(L, (0, 0, 0), (-2, 0, 0))}}
    a = {
        "idle": anim(4.0, adem(4.0, 0.02)),
        "adem": anim(5.0, adem(5.0, 0.025)),
        "inadem": anim(1.0, {"hoofd": {"rotation": golf(1.0, (-10, 0, 0), (-14, 0, 0)), "position": kf([(0, (0, 2, 2))])},
                              "body": {"scale": golf(1.0, (1.05, 1.03, 1.05), (1.08, 1.05, 1.08))}}),
        "rust": anim(3.0, {"hoofd": {"rotation": golf(3.0, (6, 0, 0), (8, 0, 0)), "position": kf([(0, (0, -2, -1))])},
                           "body": {"scale": golf(3.0, (1, 1, 1), (0.99, 0.98, 0.99))}}),
        "leg": anim(4.0, {"hoofd": {"rotation": golf(4.0, (12, 0, 0), (13, 0, 2)), "position": kf([(0, (0, -9, -6))])},
                          "arm_l": {"position": kf([(0, (0, -1, -2))])}, "body": {"scale": golf(4.0, (1, 1, 1), (1.015, 1.01, 1.015))}}),
        "poot_l": anim(1.5, {"arm_l": {"position": kf([(0, (0, 0, 0)), (0.45, (0, 14, 4)), (0.7, (0, -1, -6)), (1.5, (0, 0, 0))]),
                                       "rotation": kf([(0, (0, 0, 0)), (0.45, (-25, 0, 0)), (0.7, (5, 0, 0)), (1.5, (0, 0, 0))])}}, False),
        "poot_r": anim(1.5, {"arm_r": {"position": kf([(0, (0, 0, 0)), (0.45, (0, 14, 4)), (0.7, (0, -1, -6)), (1.5, (0, 0, 0))]),
                                       "rotation": kf([(0, (0, 0, 0)), (0.45, (-25, 0, 0)), (0.7, (5, 0, 0)), (1.5, (0, 0, 0))])}}, False),
        "schrik": anim(0.8, {"hoofd": {"rotation": kf([(0, (0, 0, 0)), (0.15, (-12, 0, 4)), (0.4, (-6, 0, -3)), (0.8, (0, 0, 0))]),
                                       "position": kf([(0, (0, 0, 0)), (0.15, (0, 2, 4)), (0.8, (0, 0, 0))])}}, False),
        "zuig": anim(0.6, {"hoofd": {"rotation": kf([(0, (0, 0, 0)), (0.3, (-6, 0, 0)), (0.6, (0, 0, 0))])}}, False),
        # the scenes after the koek (the figure)
        "hapje": anim(1.2, {"hoofd": {"rotation": golf(1.2, (2, 0, 0), (9, 0, 0)), "position": kf([(0, (0, -3, -2))])}}),
        "warm": anim(3.0, {"hoofd": {"rotation": golf(3.0, (4, 0, -3), (4, 0, 3))}, "body": {"scale": golf(3.0, (1, 1, 1), (1.02, 1.01, 1.02))}}),
        "breek": anim(2.0, {"arm_l": {"position": golf(2.0, (-4, 6, -4), (-6, 8, -6))}, "arm_r": {"position": golf(2.0, (4, 6, -4), (6, 8, -6))},
                            "hoofd": {"rotation": kf([(0, (6, 0, 0))])}}),
        "houd": anim(2.0, {"arm_l": {"position": golf(2.0, (-4, 8, -8), (-4, 9, -9))}, "hoofd": {"rotation": golf(2.0, (4, 0, -4), (4, 0, -6))}}),
    }
    return a


def anims_katje():
    return {
        "zit": anim(3.0, {"tail": {"rotation": golf(3.0, (0, -12, 0), (0, 14, 0))}, "hoofd": {"rotation": golf(3.0, (0, 0, -3), (0, 0, 5))}}),
        "idle": anim(3.0, {"tail": {"rotation": golf(3.0, (0, -10, 0), (0, 10, 0))}}),
        "blij": anim(1.0, {"hoofd": {"position": golf(1.0, (0, 0, 0), (0, 0.8, 0))}, "tail": {"rotation": golf(0.5, (0, -20, 0), (0, 20, 0), 2)}}),
        "loop": anim(0.8, {"body": {"position": golf(0.4, (0, 0, 0), (0, 0.6, 0), 2)}, "tail": {"rotation": golf(0.8, (8, -6, 0), (8, 6, 0))}}),
        "ren": anim(0.4, {"body": {"position": golf(0.2, (0, 0, 0), (0, 1.2, 0), 2), "rotation": golf(0.4, (-4, 0, 0), (4, 0, 0))},
                          "tail": {"rotation": kf([(0, (25, 0, 0))])}}),
    }


def anims_vahoegje():
    """The mount controller (RijdierEntity "beweeg"): idle, hop (walk), ren (run), sprong (in the air: the wings flap)."""
    def stap(L, hoek, hob):
        return {"leg_fl": {"rotation": golf(L, (hoek, 0, 0), (-hoek, 0, 0))}, "leg_br": {"rotation": golf(L, (hoek, 0, 0), (-hoek, 0, 0))},
                "leg_fr": {"rotation": golf(L, (-hoek, 0, 0), (hoek, 0, 0))}, "leg_bl": {"rotation": golf(L, (-hoek, 0, 0), (hoek, 0, 0))},
                "body": {"position": golf(L / 2, (0, 0, 0), (0, hob, 0), 2)}, "hoofd": {"rotation": golf(L / 2, (0, 0, 0), (3, 0, 0), 2)},
                "tail": {"rotation": golf(L, (0, -8, 0), (0, 8, 0))},
                "vleugel_l": {"rotation": golf(L, (0, 0, -4), (0, 0, 4))}, "vleugel_r": {"rotation": golf(L, (0, 0, 4), (0, 0, -4))}}
    flap = lambda L: {"vleugel_l": {"rotation": kf([(0, (0, 0, -40)), (L / 2, (0, 0, 32)), (L, (0, 0, -40))])},
                      "vleugel_r": {"rotation": kf([(0, (0, 0, 40)), (L / 2, (0, 0, -32)), (L, (0, 0, 40))])},
                      "body": {"position": kf([(0, (0, 0, 0)), (L / 2, (0, 2, 0)), (L, (0, 0, 0))])},
                      "tail": {"rotation": kf([(0, (10, 0, 0)), (L / 2, (-6, 0, 0)), (L, (10, 0, 0))])},
                      "leg_fl": {"rotation": kf([(0, (-35, 0, 0))])}, "leg_fr": {"rotation": kf([(0, (-35, 0, 0))])},
                      "leg_bl": {"rotation": kf([(0, (35, 0, 0))])}, "leg_br": {"rotation": kf([(0, (35, 0, 0))])}}
    return {
        "idle": anim(3.0, {"body": {"scale": golf(3.0, (1, 1, 1), (1.015, 1.01, 1.015))}, "tail": {"rotation": golf(3.0, (0, -6, 0), (0, 6, 0))},
                           "vleugel_l": {"rotation": golf(3.0, (0, 0, 0), (0, 0, -5))}, "vleugel_r": {"rotation": golf(3.0, (0, 0, 0), (0, 0, 5))},
                           "hoofd": {"rotation": golf(3.0, (0, 0, 0), (-3, 0, 0))}}),
        "hop": anim(0.9, stap(0.9, 26, 0.8)),
        "ren": anim(0.5, stap(0.5, 38, 1.6)),
        "sprong": anim(0.5, flap(0.5)),
    }


ANIMS = {"vr_zone11_finale_keizer": (anims_keizer, "keizer"), "vr_zone11_finale_katje": (anims_katje, "katje"), "vr_eco_vahoegje": (anims_vahoegje, "vahoegje")}


def botten(bron):
    with open(os.path.join(BRON, bron + ".geo.json"), encoding="utf-8") as f:
        return json.load(f)["minecraft:geometry"][0]["bones"]


def assets(a, w=vw._schrijf_json):
    geo = os.path.join(a, "geckolib", "models", "entity")
    ani = os.path.join(a, "geckolib", "animations", "entity")
    td = os.path.join(a, "textures", "entity")
    for d in (geo, ani, td):
        os.makedirs(d, exist_ok=True)
    for bron, mid in MODELLEN.items():
        with open(os.path.join(BRON, bron + ".geo.json"), encoding="utf-8") as f:
            g = json.load(f)
        g["minecraft:geometry"][0]["description"]["identifier"] = "geometry." + mid
        with open(os.path.join(geo, mid + ".geo.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(g, f, separators=(",", ":"))
            f.write("\n")
        shutil.copyfile(os.path.join(BRON, bron + ".png"), os.path.join(td, mid + ".png"))
    for bron, mid in MASKERS.items():
        shutil.copyfile(os.path.join(BRON, bron + ".png"), os.path.join(td, mid + ".png"))
    for mid, (maak, bron) in ANIMS.items():
        an = maak()
        bones = botten(bron)
        namen = {b["name"] for b in bones}
        for naam, x in an.items():
            for b in x["bones"]:
                assert b in namen, f"{mid}: anim {naam} moves unknown bone {b}"
        an = geckodraai.anims(an, bones)
        with open(os.path.join(ani, mid + ".animation.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(vw.anim_bestand(an), f, separators=(",", ":"))
            f.write("\n")
    # this slice's own places (none yet; the file exists so Z11WereldPlekken reads every source)
    w(PL, {"_": "GENERATED by tools/features/vadsrijk_zone11_finale.py (slice finale); later sources override by id", "gebouwd": False, "plekken": {}})
    return len(MODELLEN)


# =====================================================================================================================
# texts
# =====================================================================================================================
SCENES = {
    "binnenkomst": ("De Lege Schaal", "het enige wat hij nooit kreeg", [
        "De bodem is grijs en glad, als een bord dat heel vaak is afgelikt.",
        "Er ligt een dun laagje grauwe vads in, als een plasje na de regen.",
        "Rondom, langs de hele rand, ligt iets groots. Het beweegt. Het is een rug.",
        "Een kop komt over de rand, zo groot als een huis, met een kroontje erop zo groot als een emmertje. Het past niet. Het heeft nooit gepast.",
        "Twee ogen gaan open, half. Rood, Mika-rood, als twee kooltjes die nog net gloeien: het enige in de hele kom dat kleur heeft.",
        "Zijn wangen zijn ingevallen. Hij is gewoon een Mika. Een heel grote, heel hongerige Mika.",
        "\"Wie.\" Lange stilte. \"Komt er. Iets. Brengen.\"",
    ]),
    "hapje": ("De Lege Schaal", "een tel", [
        "Je legt de pluiskoek in zijn poot. Hij is een beetje zwart aan de onderkant. Een beetje meer zwart dan eerst; hij is de hele reis mee geweest.",
        "Hij neemt een hapje. Het kruimelt. Er valt een kruimel op zijn kin.",
        "Een tel gloeit hij warm, net als het keukenkatje in Nogdieper. Roze, vanuit zijn buik.",
        "Iedereen die het ooit zag, wacht tot het weer weggaat. Het gaat niet weg.",
        "Hij kijkt naar de koek. Heel lang. \"Dit. Is. Niet. Gepakt.\"",
        "Jij: \"Nee. Het is voor jou.\"",
        "Het spinnen stopt. Dan begint het opnieuw, maar anders: zacht, warm, als een kat op schoot. Niet als een molensteen.",
    ]),
    "wie_wil_er_nog": ("De Lege Schaal", "wie wil er nog?", [
        "De Keizer houdt de koek vast. Dan doet hij iets wat hij nog nooit gedaan heeft. Hij breekt de koek in tweeen.",
        "Hij houdt de ene helft naar je toe. Zijn stem is heel klein. \"...Wie. Wil. Er. Nog?\"",
        "Hij vergeet een punt. \"Wie wil er nog.\"",
        "Vahoegje springt van de rand, de Schaal in, en hapt de helft uit zijn poot. Hij boert een roze wolk.",
        "En de Schaal loopt vol. Niet uit de buizen. Uit hem.",
        "Alles wat hij negenhonderd jaar heeft gepakt, stroomt eruit nu hij een keer iets weggeeft. Roze, warm, glanzend.",
        "Het klotst tegen je voeten, je knieen.",
        "Hij wordt kleiner terwijl de Schaal voller wordt.",
    ]),
    "het_oog": ("De Lege Schaal", "het Oog", [
        "Boven de Schaal draait het Oog. Het kijkt naar beneden, naar de volle Schaal.",
        "Het knippert. Voor het eerst.",
        "Het wordt roze. Van de rand naar het midden, als een wang die bloost. Het krijgt een guhgezichtje.",
        "Het blijft hangen, laag en lief, als tweede maan.",
    ]),
    "klein_katje": ("De Lege Schaal", "een klein katje", [
        "Op de bodem van een volle Schaal, op een eilandje van zijn eigen staart, zit een klein katje.",
        "Mager, grauw met een roze glans, met rode Mika-oogjes die voor het eerst niet hongerig kijken. Met een kroontje.",
        "Het kroontje past. Precies.",
        "Het katje kijkt naar zijn halve koek. Het kijkt naar jou.",
        "\"...Dank je.\"",
        "Boven op het balkon valt Krabbel flauw. Iemand vangt hem. Het is Manchego, met zijn handen vol sokken.",
        "Dan doet het katje wat Mika's altijd doen. Het rent weg. Met de koek.",
        "De burcht uit, de trap af, naar het westen.",
    ]),
    "vahoegje_groot": ("Vahoegje", "groot genoeg", [
        "Vahoegje springt in de volle Schaal en duikt onder. Er komen roze belletjes boven. Heel veel.",
        "Dan komt er een kop boven, en nog een stuk nek, en vleugels, en nog meer vleugels.",
        "Hij is groot. Groot genoeg om op te zitten. Hij schudt zich uit als een hond en iedereen op het balkon is roze en nat.",
        "Hij gaat voor je liggen. Hij kijkt over zijn schouder. Hij wacht.",
    ]),
    "vleugels": ("Vahoegje", "de lucht die je kent", [
        "Een grote schaduw. Vahoegnir, de moeder-draak, landt op de burchtmuur. Ze is roze en enorm. Vahoegje piept en duikt tegen haar aan.",
        "Vahoegnir: \"Kijk eens aan. Groot genoeg om iemand te dragen. Ik droeg ooit niemand. Ik had het moeten doen.\"",
        "Vahoegnir: \"Hij is nu van jou, ridder. Klim maar op. Op de grond haalt niemand hem in. Niemand. Hooguit even hard.\"",
        "Vahoegje: het snelste rijdier dat er is (net zo snel als de Guhwolf).",
        "Vahoegje spreidt zijn vleugels. Hij springt. Hij komt een meter van de grond. Hij ploft terug. Hij kijkt beteuterd.",
        "Vahoegnir (lacht, warm): \"Nog niet, kleintje. Een draak vliegt alleen boven land dat hij kent. Elk hoekje. Elk kampvuur. Elk verstopt knuffeltje.\"",
        "Vahoegnir: \"Anders verdwaal je in de wolken. Dat is mij ook gebeurd.\"",
        "Vahoegnir (tegen jou): \"En hij kent het land zoals jij het kent. Ken jij een land helemaal, dan kent hij de lucht erboven.\"",
        "Vahoegnir: \"Ga maar kijken. Hoekjes zoeken. Kampvuren aansteken. Hij wacht wel. Draken zijn geduldig. Behalve ik.\"",
    ]),
    "bloeiwegen": ("Het Keizerrijk", "De Bloeiwegen", [
        "Vahoegnir spreidt haar vleugels: \"Deze ene keer draag ik jullie. Ik ken de weg. Ik ken alle wegen.\"",
        "Over de Burcht. Over de groene trap. Over de stad vol kleur, waar Mevrouw Volgende nog steeds danst.",
        "Over de bloeiende buizen van de Pompgordel, waar guhs op draisines rijden. Over de dorpen, waar Pikkie met Flapoor op het dak van het derde huisje zit en zwaait.",
        "De Vadsleidingen zijn overal dood en vol bloesem. Ze lopen als roze lijnen over de hele wereld, naar het westen.",
        "Op de kaart heten ze nu De Bloeiwegen. Een roze golf rolt over de wereldkaart naar links, tot aan Knuffelkamp.",
        "Vahoegnir zet je af bij de poortmond van De Holle Berg, aan de kant van Onderdak, en vliegt door naar de vulkaan aan de horizon.",
    ]),
    "aftiteling": ("Het Vadsrijk", "einde van het continent", []),
    "na_de_aftiteling": ("Knuffelkamp", "nog eentje?", [
        "Avond op Knuffelkamp. Het kampvuur. Kok Knapperkorst bakt koekjes. Boven het water hangen twee manen. Een is roze, met een gezichtje.",
        "Uit de bosjes komt een klein mager katje met rode Mika-oogjes en een kroontje dat precies past. Het heeft een halve koek bij zich. Die is op.",
        "Het steekt zijn pootje uit.",
        "\"...Nog eentje?\"",
        "Kok: \"Natuurlijk, lieverd. Ze zijn een beetje zwart aan de onderkant. Dat hoort zo.\"",
    ]),
}

AFTITELING = [
    "* Het Vadsrijk", "", "Het continent is af.", "Van Zwamzoet tot de Lege Schaal.", "",
    "* De eilanden", "Zwamzoet", "De Splinterpieken", "De Schemerwortel", "De Lampionkust", "Hoogvads", "",
    "* Het vasteland", "Het Zijdeland", "Vadswatt", "Het Piep Paradijs", "Het Ridderrijk", "Het Opengeslagen Boek", "De Holle Berg", "Het Keizerrijk", "",
    "* De vijf Vingers", "Hertogin Ringeling", "Kanselier Wijsneus", "Generaal Brie van Bluf", "Graaf Piepvel", "Maarschalk Drukduim", "",
    "* Met dank aan", "Kok Knapperkorst, voor de pluiskoek", "Knus, voor alle sjaals en sokken", "Krabbel, voor het mooiste rapport ooit: VOL",
    "Vahoegnir, die de weg kent", "Vahoegje, die gegroeid is", "En jou, omdat je niet opgaf.", "",
    "* De Grauwe Keizer-Mika", "een klein katje met een kroontje dat past", "", "Wie wil er nog?", "", "",
    "* Tot de volgende keer", "Gebroken Hemel wacht. De vulkaan aan de horizon ook.", "", "VAHOEG!",
]
assert len(AFTITELING) == AFTITELING_REGELS, len(AFTITELING)


def teksten():
    t = {}
    for sid, (titel, onder, regels) in SCENES.items():
        t[T + f"scene.{sid}.titel"] = titel
        t[T + f"scene.{sid}.onder"] = onder
        for i, r in enumerate(regels):
            t[T + f"scene.{sid}.{i}"] = r
    t[T + "scene.na_de_aftiteling.5"] = t[T + "scene.na_de_aftiteling.briefjes"] = ("Naast het katje ligt een stapeltje briefjes met kleurpotlood. Het katje leest. Het lacht. Voor het eerst. "
                                                "Het is een heel klein lachje. Je hoort het bijna niet.")
    for i, r in enumerate(AFTITELING):
        t[T + f"aftiteling.{i}"] = r if r else " "
    t.update({
        "entity.guhs.vr_zone11_finale_keizer": "De Grauwe Keizer-Mika",
        "entity.guhs.vr_zone11_finale_poot": "Poot van de Keizer",
        "entity.guhs.vr_zone11_finale_ding": "Ding van de Lege Schaal",
        "entity.guhs.vr_zone11_finale_figuur": "Figuur",
        T + "keizer": "De Grauwe Keizer-Mika",
        T + "keizer.onder": "Het enige wat hij nooit kreeg",
        T + "titel": "De Lege Schaal",
        T + "titel.onder": "Alleen jij en de Keizer",
        T + "bouw": "De Lege Schaal wordt voor je klaargezet... (een paar tellen)",
        T + "binnen": "Je staat op het balkon boven de Lege Schaal. Krabbel blijft boven. Je gaat alleen naar beneden. Zo moet het. Daal de wenteltrap af.",
        T + "binnen.opnieuw": "Een herinnering: je staat weer op het balkon boven de Lege Schaal. (Zonder buit; de scenes komen terug.)",
        T + "opnieuw.nog_niet": "Je kunt de Lege Schaal pas opnieuw beleven als je hem een keer hebt gevuld.",
        T + "vol": "Alle Lege Schalen zijn nu bezet. Probeer het zo nog eens.",
        T + "opties": "Toegankelijkheid:",
        T + "optie.grijs.aan": "[Grijs beeld: aan]",
        T + "optie.grijs.uit": "[Grijs beeld: uit, alleen een rand]",
        T + "optie.flits.aan": "[Flitsen: aan]",
        T + "optie.flits.uit": "[Flitsen: uit]",
        T + "optie.steuntje.aan": "[Steuntje van Vahoegje: aan]",
        T + "optie.steuntje.uit": "[Steuntje van Vahoegje: uit]",
        T + "verlaat.knop": "[De Schaal verlaten]",
        T + "verlaat.niet": "Je bent niet in de Lege Schaal (of er speelt net een scene).",
        T + "verlaten": "Je klimt de trap weer op. De fase die je bereikte, onthoudt de Schaal.",
        T + "fase.greep": "De Greep",
        T + "fase.greep.onder": "Draai de vier kranen dicht",
        T + "fase.oog": "Het Oog",
        T + "fase.oog.onder": "Lantaarn aan, spiegel draaien, roze straal op het Oog",
        T + "fase.lege_maag": "De Lege Maag",
        T + "fase.lege_maag.onder": "Blijf in een warm plekje als hij inademt",
        T + "fase.laatste_pootje": "Het Laatste Pootje",
        T + "fase.laatste_pootje.onder": "...",
        T + "keizer.zegt.1": "Ik. Heb. Alles. Gepakt. Het is. Nooit genoeg.",
        T + "keizer.zegt.2": "Mijn Oog. Ziet alles. Wat er nog is. Het is. Bijna op.",
        T + "keizer.zegt.3": "Geef. Het. Mij. Al je kleur. Dan ben ik. Eindelijk. Vol.",
        T + "keizer.zegt.4": "...Waarom. Geef. Jij. Niet. Op.",
        T + "wacht": "Hij kijkt nog niet naar je. Ga eerst naar beneden.",
        T + "niks_te_pakken": "Er valt niks meer te pakken.",
        T + "kraan.dicht": "De buis valt slap en loopt vol bloesem. Kranen dicht: %s van %s",
        T + "kraan.al": "Die kraan is al dicht.",
        T + "greep.raak": "Een grauwe buis grijpt je. Loop rondjes!",
        T + "poot.open": "De poot ligt! Raak hem nu (2 tellen).",
        T + "oog.treffer": "De roze straal raakt het Oog! Het knippert roze. Treffers: %s van %s",
        T + "lantaarn.aan": "De lantaarn brandt. Draai de spiegel ernaast tot de straal het Oog raakt.",
        T + "spiegel.donker": "Zonder licht kaatst de spiegel niks. Steek eerst de lantaarn ernaast aan.",
        T + "maag.rust": "Hij rust. Sla zijn neus en zijn poten!",
        T + "mand.vol": "Vahoegje vult je mand. Gaven: %s",
        T + "mand.leeg": "Je mand is leeg. Vahoegje staat bij de rand met een mand in zijn bek.",
        T + "warm.vol": "Dit warme plekje brandt nog fel.",
        T + "warm.aan.0": "Je legt een gave bij het lampje van Kaarsvet. Het brandt weer. Gaven over: %s",
        T + "warm.aan.1": "Je legt een gave bij de soepketel van Pikhouweel. Hij dampt weer. Gaven over: %s",
        T + "warm.aan.2": "Je legt een gave bij het potje kleur van Moeder Kwast. Het gloeit weer. Gaven over: %s",
        T + "warm.aan.3": "Je legt een gave bij de sok van Nogsteeds. Hij is weer warm. Gaven over: %s",
        T + "pootje.hint.1": "Je wapen helpt hier niet.",
        T + "pootje.hint.2": "Vahoegje duwt met zijn snuit tegen je tas.",
        T + "pootje.hint.3": "Doe je wapen weg. Geef hem wat je hebt.",
        T + "pootje.wapen": "Je wapen helpt hier niet. Doe het weg (een lege hand, of de pluiskoek).",
        T + "plat": "Het wordt koud. Vahoegje blaast een roze wolkje in je gezicht. Je staat weer op de rand.",
        T + "steuntje": "Vahoegje zit nu naast je. Hij wil helpen. Hij is een draakje. Hij helpt toch.",
        T + "steuntje.schild": "Een roze schildje van Vahoegje vangt de klap op!",
        T + "deur.krabbel": "Krabbel wacht bij de trap naar beneden. Praat eerst met hem.",
        T + "deur.klaar": "De Schaal is vol. Opnieuw beleven kan via de Gids (Herinneringen).",
        T + "rit": "Wat gaat hij hard! Bij Kamp Laatste Tree spreidt Vahoegnir haar vleugels...",
        T + "katje.zegt": "...nog eentje?",
        T + "vleugels.samenvatting": ("Vahoegje: overal het snelste rijdier (net zo snel als de Guhwolf). Vliegen boven de eilanden: zone 1 tot en met 5 op "
                                      "100 % in je Verkenningsboek. Vliegen boven het vasteland: zone 6 tot en met 11 op 100 %. Kijk in de Gids, "
                                      "bladzijde Vleugels. Waar het nog niet mag: een sprongetje met de vleugels, en hij zakt zacht."),
        T + "paneel.titel": "Vahoegje",
        T + "paneel.rijden": "Rijden: Vahoegje loopt overal, zo snel als het snelste rijdier dat er is.",
        T + "paneel.eilanden": ("Vliegen boven de eilanden: heb je de eerste 5 zones (Zwamzoet tot en met Hoogvads) allemaal op 100 % in je "
                                "Verkenningsboek, dan vliegt hij boven die vijf zones."),
        T + "paneel.vasteland": ("Vliegen boven het vasteland: heb je alle zones van het vasteland (zone 6 tot en met 11) op 100 %, dan vliegt hij ook "
                                 "overal op het vasteland. Het Piep Paradijs telt niet mee, maar daar mag hij dan ook vliegen."),
        T + "paneel.gids": "Waar het (nog) niet mag, is hij een landrijdier: spring je, dan doet hij een sprongetje met zijn vleugels en zakt hij zacht. Waar je nog bent, zie je in de Gids op de bladzijde Vleugels.",
        T + "paneel.kaart.eilanden": "Eilanden: %s van de 5",
        T + "paneel.kaart.vasteland": "Vasteland: %s van de %s",
        T + "paneel.vliegt": "Vahoegje vliegt hier.",
        T + "paneel.klik": "(klik om verder te gaan)",
        T + "kaart.titel": "De Bloeiwegen",
        T + "kaart.onder": "Tot aan Knuffelkamp.",
        T + "hud.bouw": "De Schaal wordt klaargezet...",
        T + "hud.aankomst": "Daal de wenteltrap af naar de bodem.",
        T + "hud.kranen": "Kranen dicht: %s van 4 (houd vast)",
        T + "hud.treffers": "Treffers op het Oog: %s van 4",
        T + "hud.adem": "Hij ademt in! Sta in een warm plekje.",
        T + "hud.rust": "Rust: sla zijn neus en zijn poten!",
        T + "hud.gaven": "Gaven in je mand: %s",
        T + "hud.pootje": "Geef hem wat je hebt (rechtermuisknop op de poot).",
        T + "hud.steun": "Vahoegje zit naast je (steuntje)",
        T + "hud.plat": "Plat in deze fase: %s",
        "vadsrijk.uhud.deel.zone11finale": "De Lege Schaal",
        # Vahoegje's end form (rijdier.VahoegjeGroei)
        "vadsrijk.rijdier.vacht.vahoegje.naturel": "Vahoegje",
        "vadsrijk.rijdier.vacht.vahoegje.avondroze_vahoegje": "Avondroze Vahoegje",
        "vadsrijk.rijdier.bron.api.zone11_avondroze": "Breng het Verkenningsboek van Het Keizerrijk op 100 %.",
        "vadsrijk.vahoegje.avondroze": "Het Verkenningsboek van Het Keizerrijk is vol! Vahoegje krijgt de kleur van de avond: Avondroze Vahoegje staat in je garderobe.",
    })
    for k, v in t.items():
        assert "—" not in v and "–" not in v, k
    return t


def build(h):
    assets(h.A, h.w)
    for k, nl in teksten().items():
        h.lang(k, nl, nl)   # (en_us gets the same Dutch text)


def _direct():
    a = os.path.join("src", "main", "resources", "assets", "guhs")
    n = assets(a)
    t = teksten()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(a, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(t)
        vw._schrijf_json(p, data)
    print(f"vadsrijk_zone11_finale: {n} models, {len(t)} texts")


if __name__ == "__main__":
    _direct()
