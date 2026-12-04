"""
125-z10-wiki: the extra cards of zone 10 (De Holle Berg) on its zone hub, tab Overzicht, next to the guide topics: the dungeon De Diepe Mijn,
the four games, the three mounts, the five pets and the music of the mountain. The names and tips come from the game's lang (so they follow
the game); the glue sentences are the site's own. Nothing here may tell a reveal of onthulling.py: every game text goes through
onthulling.verboden first (a line that tells is left out), and the hidden hall is only "deep in the mountain".
Published with the hub (data-zone 10): --open-zones 9 never writes it. (z10-afwerking: + the deco recipes, game prizes and cosmetics.)
"""
from .pages import ESC, th as t, p, slug   # (th: the texts below are escaped with ESC already)
from . import onthulling

SPELLEN = (("lorrierace", "Lorriemeester Remmeloos runs the race from the lorry tower on the top terrace of Dieptal: down the rails, six at a time.",
            "Lorriemeester Remmeloos laat de race beginnen bij de lorrietoren op het bovenste terras van Dieptal: over de rails omlaag, met z'n zessen tegelijk."),
           ("kristalstemmen", "In De Kristalkathedraal Hartwachtster Zoemtoon sings a note and the crystal columns sing it back: sing along with the right one.",
            "In De Kristalkathedraal zingt Hartwachtster Zoemtoon een toon en zingen de kristalzuilen hem terug: zing mee met de goeie."),
           ("koekjespers", "On the quay of De Grote Pers: press biscuits together, for the refugees of De Vluchthoek. A tray of biscuits for Onderdak gives a Duimkoekje, once a day.",
            "Op de kade van De Grote Pers: samen koekjes persen, voor de vluchtelingen in De Vluchthoek. Een bak koekjes voor Onderdak geeft een Duimkoekje, een keer per dag."),
           ("echospel", "Somewhere deep in the mountain an echo repeats a row of bells. Ring it back. You will find it when you get there.",
            "Ergens diep in de berg zingt een echo een rij belletjes voor. Bel hem na. Je vindt het vanzelf als je er komt."))


def _tx(b, key):
    """(nl, en) of a lang key, or ("", "") when it is missing or would tell a reveal."""
    if not b.heeft(key):
        return "", ""
    nl, en = b.bron_tx(key)
    if onthulling.verboden("zone10", nl) or onthulling.verboden("zone10", en):
        return "", ""
    return nl.replace("%%", "%"), en.replace("%%", "%")


def _kaart(titel_en, titel_nl, inner):
    return f'<div class="kaartje"><h3>{t(ESC(titel_en), ESC(titel_nl))}</h3>{inner}</div>'


def kaartjes(b, z, P):
    """The cards (HTML) for the zone-10 hub, or "" for any other zone."""
    if z["id"] != "zone10":
        return ""
    uit = []
    # De Diepe Mijn
    bazen = [x for x in b.d["bazen"] if x["zone"] == "zone10" and x["soort"] == "kerker"]
    kn = _tx(b, "vadsrijk.zone10kerker.naam")[0] or "De Diepe Mijn"
    mijn = (p("The dungeon of the mountain, for 1 to 5 players (recommended lv 88-89). Its door is Schacht Nul, the oldest shaft, at the bottom of De Put in Dieptal. "
              "It opens after the main quest 'Wie wil er nog?': Oude Bikkel hums the work song and the door swings open. Take friends. And soup.",
              "De kerker van de berg, voor 1 tot 5 spelers (aanbevolen lv 88-89). De deur is Schacht Nul, de oudste schacht, onderin De Put in Dieptal. "
              "Hij gaat open na de hoofdquest 'Wie wil er nog?': Oude Bikkel neuriet het werklied en de deur zwaait open. Neem vrienden mee. En soep.")
            + (f'<p><b>{t("Bosses", "Bazen")}:</b> ' + ", ".join(f'<a href="{b.r(P)}bazen/{slug(x["id"])}.html">{ESC(x["naam"])}</a>' for x in bazen) + "</p>" if bazen else ""))
    uit.append(_kaart(kn, kn, mijn))
    # the games
    li = ""
    for sid, en, nl in SPELLEN:
        naam = _tx(b, f"vadsrijk.z8spelen.spel.zone10_{sid}")
        if not naam[0]:
            continue
        li += f"<li><b>{t(ESC(naam[1]), ESC(naam[0]))}</b>: {t(ESC(en), ESC(nl))}</li>"
    if li:
        uit.append(_kaart("Games in the mountain", "Spellen in de berg",
                          f"<ul>{li}</ul>" + p("Three stars in a game give a prize for home or a new look for your mount. Two players together? Then you get a hand.",
                                               "Drie sterren in een spel geven een prijsje voor thuis of een nieuw uiterlijk voor je rijdier. Met z'n tweeën? Dan krijg je een handje hulp.")))
    # the mounts
    li = ""
    for rid in ("mijnlorre", "rotsbok", "glimrups"):
        naam = _tx(b, f"vadsrijk.economie.rijdier.{rid}")
        tip = _tx(b, f"vadsrijk.zone10rijdieren.tip.{rid}")
        if not naam[0]:
            continue
        vacht = [_tx(b, k) for k in sorted(k for k in b._lang()[0] if k.startswith(f"vadsrijk.rijdier.vacht.{rid}.") and not k.endswith(".naturel"))]
        li += (f"<li><b>{t(ESC(naam[1]), ESC(naam[0]))}</b>" + (f": {t(ESC(tip[1].split(': ', 1)[-1]), ESC(tip[0].split(': ', 1)[-1]))}" if tip[0] else "")
               + (f' <small class="muted">({t("also as", "ook als")} {", ".join(t(ESC(v[1]), ESC(v[0])) for v in vacht if v[0])})</small>' if vacht else "") + "</li>")
    if li:
        uit.append(_kaart("Mounts", "Rijdieren", f"<ul>{li}</ul>"
                          + p("Each one comes from a side quest in the mountain. On the rails the lorry drives by itself; in Onderdak you can borrow the resistance's lorry at the bell of the lorry station.",
                              "Elk komt uit een zijquest in de berg. Op de rails rijdt de lorre vanzelf; in Onderdak leen je de verzetslorrie bij de bel van het lorriestation.")
                          + f'<p><a href="{b.r(P)}systemen/rijdieren.html">{t("All mounts", "Alle rijdieren")}</a></p>'))
    # the pets
    li = ""
    for hid in ("mijnkanarie", "lichtpitje", "kristalslakje", "grotvleermuisje", "salamandertje"):
        naam, bron = _tx(b, f"vadsrijk.huisdier.{hid}.naam"), _tx(b, f"vadsrijk.huisdier.{hid}.bron")
        if naam[0]:
            li += f"<li><b>{t(ESC(naam[1]), ESC(naam[0]))}</b>" + (f": {t(ESC(bron[1]), ESC(bron[0]))}" if bron[0] else "") + "</li>"
    if li:
        uit.append(_kaart("Pets", "Huisdieren", f"<ul>{li}</ul>"))
    # for home and to wear (z10-afwerking: the deco recipes "naar huis", the prizes of the games, the cosmetics of the bosses)
    rec = [r for r in ((b.d.get("ambachten") or {}).get("recepten") or []) if r["id"].startswith("post_zone10_")]
    li = ""
    for r in sorted(rec, key=lambda r: r["level"]):
        sid = r["id"][len("post_zone10_"):]
        naam, uitleg = _tx(b, f"block.guhs.vr_zone10_sier_{sid}"), _tx(b, f"vadsrijk.zone10afwerking.sier.{sid}")
        naam = naam if naam[0] else _tx(b, f"block.guhs.vr_zone10_spel_{sid}")
        if not naam[0]:
            continue
        amb = {"smeden": ("Smithing", "Smeden"), "koken": ("Cooking", "Koken")}.get(r["ambacht"], (r["ambacht"], r["ambacht"]))
        li += (f"<li><b>{t(ESC(naam[1]), ESC(naam[0]))}</b> <small class=\"muted\">({t(ESC(amb[0]), ESC(amb[1]))} {r['level']})</small>"
               + (f": <i>{t(ESC(uitleg[1]), ESC(uitleg[0]))}</i>" if uitleg[0] else "") + "</li>")
    prijs = [_tx(b, f"block.guhs.vr_zone10_spel_{k}") for k in ("echobel", "koekjesschaal")]
    kl = [x for x in ((b.d.get("kleding") or {}).get("dingen") or []) if str(x.get("id", "")).startswith("zone10_")]
    inner = ""
    if li:
        inner += (p(ESC("Decorations you make yourself and that go straight home (the recipes 'naar huis'):"),
                    ESC("Versiering die je zelf maakt en die meteen naar huis gaat (de recepten 'naar huis'):")) + f"<ul>{li}</ul>")
    if any(x[0] for x in prijs):
        inner += p(ESC("Three stars in the Echo Game or the Biscuit Press: ") + ", ".join(t(ESC(x[1]), ESC(x[0])) for x in prijs if x[0]) + ".",
                   ESC("Drie sterren in het Echospel of de Koekjespers: ") + ", ".join(t(ESC(x[1]), ESC(x[0])) for x in prijs if x[0]) + ".")
    if kl:
        inner += (f'<p><b>{t("For the Kledingkast", "Voor de Kledingkast")}:</b></p><ul>'
                  + "".join(f"<li><b>{ESC(x['naam'])}</b>" + (f": {ESC(x['bron'])}" if x.get("bron") and not onthulling.verboden("zone10", x["bron"]) else "") + "</li>" for x in kl)
                  + f'</ul><p><a href="{b.r(P)}systemen/kledingkast.html">{t("The Kledingkast", "De Kledingkast")}</a></p>')
    if inner:
        uit.append(_kaart("For home and to wear", "Voor thuis en om aan te trekken", inner))
    # the music
    schijf = _tx(b, "jukebox_song.guhs.zone10_slaap_maar_berg")
    uit.append(_kaart("Music", "Muziek", p(
        "Every hall of the mountain has its own music, and a boss fight its own tune. In Onderdak the lanterns rattle up in the morning and the soup bell rings; "
        "in Dieptal the miners' choir sings the new shift in: 'Een, twee, hak! Een, twee, soep!'"
        + (f" Whoever finishes 'Het hart van de berg' gets the music disc {schijf[1]}." if schijf[0] else ""),
        "Elke hal van de berg heeft zijn eigen muziek, en elk baasgevecht zijn eigen deuntje. In Onderdak ratelen 's ochtends de lantaarns omhoog en gaat de soepbel; "
        "in Dieptal zingt het mijnwerkerskoor de nieuwe ploeg naar binnen: 'Eén, twee, hak! Eén, twee, soep!'"
        + (f" Wie 'Het hart van de berg' uitspeelt, krijgt de muziekschijf {schijf[0]}." if schijf[0] else ""))))
    return "".join(uit)
