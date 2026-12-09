"""
126-z11-wiki: the extra cards of zone 11 (Het Keizerrijk) on its zone hub, tab Overzicht, next to the guide topics: the four rings and their
walls, the Uitgeholden (give, three times), the four games, the mounts and the pipe network, the pets, the music. The names and tips come
from the game's lang (so they follow the game); the glue sentences are the site's own.

The spoiler rule (BOUWPLAN11 10, onthulling.py): nothing of hq14+ (the kitten, the Kinderbriefjes, the raid, the finale, what comes after).
So: no word about what happens behind De Duimpoort, every game text goes through onthulling.verboden first (a line that tells is left out),
and the pet of the end, the last mount look and the after-finale things are not listed. Published with the hub (data-zone 11):
--open-zones 10 never writes it.
"""
from .pages import ESC, th as t, p
from . import onthulling

SPELLEN = (("geefronde", "Ring the dinner bell on the square of Stilleveen: six long tables want soup, socks, lamps and biscuits before the Great Village Pump slurps them up.",
            "Luid de feestbel op het plein van Stilleveen: zes lange tafels willen soep, sokken, lampjes en koekjes, voor de Grote Dorpspomp ze opslurpt."),
           ("leidingpuzzel", "On the wall panel of a pump station of De Pompgordel: turn the pipes until the water runs to the kitchen garden instead of to the walls.",
            "Op het wandpaneel van een pompstation in De Pompgordel: draai de buizen tot het water naar de moestuin loopt in plaats van naar de muren."),
           ("stempelspel", "Ring the little bell of Het Grote Loket in Grauwhoven: stamp every form by the rules, which get one rule longer every time.",
            "Bel het belletje van Het Grote Loket in Grauwhoven: stempel elk formulier volgens het reglement, dat elke keer een regel langer wordt."),
           ("posterplakken", "Take the glue bucket on a square of Grauwhoven: paste children's drawings over the grey posters, out of the light of the Oogje.",
            "Pak de plakemmer op een plein van Grauwhoven: plak kindertekeningen over de grauwe posters, buiten het licht van het Oogje."))
RIJDIEREN = ("ploegos", "pompdraisine", "formulierenvlieger")
HUISDIEREN = ("bloeilammetje", "pompmuisje", "stempelpootje", "kleurvlekje")   # (not the one of the end: onthulling.Z11_HUISDIER_WEG)


def _tx(b, key):
    """(nl, en) of a lang key, or ("", "") when it is missing or would tell something of hq14+."""
    if not b.heeft(key):
        return "", ""
    nl, en = b.bron_tx(key)
    if onthulling.verboden("zone11", nl) or onthulling.verboden("zone11", en):
        return "", ""
    return nl.replace("%%", "%"), en.replace("%%", "%")


def _kaart(titel_en, titel_nl, inner):
    return f'<div class="kaartje"><h3>{t(ESC(titel_en), ESC(titel_nl))}</h3>{inner}</div>'


def kaartjes(b, z, P):
    """The cards (HTML) for the zone-11 hub, or "" for any other zone."""
    if z["id"] != "zone11":
        return ""
    uit = []
    # the rings and their walls
    uit.append(_kaart("Four rings, four walls", "Vier ringen, vier muren", p(
        "Het Keizerrijk lies in rings round the burcht you can see from everywhere: De Bezette Dorpen, De Pompgordel, the grey capital Grauwhoven and "
        "De Hongertrappen. Every ring ends at a wall with a gate, and above every gate glows an empty setting. A wall opens with the right Keizersring "
        "(the rings of the Vingers you cheered up on the continent) and the main story of the ring before it. Not a level lock: a story lock. Only "
        "for you: a friend whose wall is still shut stays outside.",
        "Het Keizerrijk ligt in ringen om de burcht die je overal ziet: De Bezette Dorpen, De Pompgordel, de grauwe hoofdstad Grauwhoven en "
        "De Hongertrappen. Elke ring houdt op bij een muur met een poort, en boven elke poort gloeit een lege vatting. Een muur gaat open met de goede "
        "Keizersring (de ringen van de Vingers die je op het continent opvrolijkte) en het hoofdverhaal van de ring ervoor. Geen levelslot: een "
        "verhaalslot. Alleen voor jou: een vriend bij wie de muur nog dicht is, blijft buiten.")
        + p("Free a ring and the grey pulls away: the land turns green and pink and the guhs eat themselves round again. Per player and for good: "
            "your friend sees his own land.",
            "Bevrijd je een ring, dan trekt het grauw weg: het land wordt groen en roze en de guhs eten zich weer rond. Per speler en voor altijd: "
            "je vriend ziet zijn eigen land.")))
    # the Uitgeholden
    uit.append(_kaart("The Uitgeholden", "De Uitgeholden", p(
        "Grey shells that only follow orders. A hollow guh asks for nothing. Give him something anyway: a biscuit, a sock, a flower from the Geefmandje. "
        "Three times. The skinny Blubs, mice and grabbed guhs need a nibble too: that counts as cheering up, without a fight. The Mika's flee in a puff of smoke, "
        "like everywhere.",
        "Grauwe omhulsels die alleen nog bevelen volgen. Een holle guh vraagt niks. Geef hem toch iets: een koekje, een sok, een bloem uit het Geefmandje. "
        "Drie keer. De magere Blubs, muisjes en gegrepen guhs willen ook een knabbel: dat telt als opvrolijken, zonder gevecht. De Mika's vluchten in een "
        "rookpluim, zoals overal.")))
    # the games
    li = ""
    for sid, en, nl in SPELLEN:
        naam = _tx(b, f"vadsrijk.z8spelen.spel.zone11_{sid}")
        if not naam[0]:
            continue
        li += f"<li><b>{t(ESC(naam[1]), ESC(naam[0]))}</b>: {t(ESC(en), ESC(nl))}</li>"
    if li:
        uit.append(_kaart("Games in the Keizerrijk", "Spellen in het Keizerrijk",
                          f"<ul>{li}</ul>" + p("Three stars in a game give a new look for your mount or a stamp rack for home. Two players together? Then you get a hand.",
                                               "Drie sterren in een spel geven een nieuw uiterlijk voor je rijdier of een stempelrekje voor thuis. Met z'n tweeën? Dan krijg je een handje hulp.")))
    # the mounts
    li = ""
    for rid in RIJDIEREN:
        naam = _tx(b, f"vadsrijk.economie.rijdier.{rid}")
        tip = _tx(b, f"vadsrijk.zone11rijden.tip.{rid}")
        if not naam[0]:
            continue
        vacht = [_tx(b, k) for k in sorted(k for k in b._lang()[0] if k.startswith(f"vadsrijk.rijdier.vacht.{rid}.") and not k.endswith(".naturel"))]
        li += (f"<li><b>{t(ESC(naam[1]), ESC(naam[0]))}</b>" + (f": {t(ESC(tip[1].split(': ', 1)[-1]), ESC(tip[0].split(': ', 1)[-1]))}" if tip[0] else "")
               + (f' <small class="muted">({t("also as", "ook als")} {", ".join(t(ESC(v[1]), ESC(v[0])) for v in vacht if v[0])})</small>' if vacht else "") + "</li>")
    if li:
        uit.append(_kaart("Mounts", "Rijdieren", f"<ul>{li}</ul>"
                          + p("Each one comes from a side quest. Once the pumps of De Pompgordel stand still, the empty Vadsleidingen are yours: ride a ramp or stair "
                              "up to a pipe on the Pompdraisine and it rides by itself, with switches and turntables. Without your own you borrow the resistance's "
                              "draisine at a camp.",
                              "Elk komt uit een zijquest. Staan de pompen van De Pompgordel stil, dan zijn de lege Vadsleidingen van jou: rij met de Pompdraisine een oprit "
                              "of trap op naar een buis en hij rijdt vanzelf, met wissels en draaischijven. Zonder eigen draisine leen je die van het verzet bij een kamp.")
                          + f'<p><a href="{b.r(P)}systemen/rijdieren.html">{t("All mounts", "Alle rijdieren")}</a></p>'))
    # the pets
    li = ""
    for hid in HUISDIEREN:
        naam, bron = _tx(b, f"vadsrijk.huisdier.{hid}.naam"), _tx(b, f"vadsrijk.huisdier.{hid}.bron")
        if naam[0]:
            li += f"<li><b>{t(ESC(naam[1]), ESC(naam[0]))}</b>" + (f": {t(ESC(bron[1]), ESC(bron[0]))}" if bron[0] else "") + "</li>"
    if li:
        uit.append(_kaart("Pets", "Huisdieren", f"<ul>{li}</ul>"))
    # the music
    schijven = [_tx(b, k) for k in ("jukebox_song.guhs.zone11_stilleveen_zingt", "jukebox_song.guhs.zone11_goedemorgen_grauwhoven")]
    schijven = [s for s in schijven if s[0]]
    uit.append(_kaart("Music", "Muziek", p(
        "Every ring has its own music, grey while the land is grey and full again once you freed it, and every field boss its own tune. "
        "Far away something grinds slowly, all the time, like a millstone."
        + (" Music discs to take home: " + ", ".join(ESC(s[1]) for s in schijven) + "." if schijven else ""),
        "Elke ring heeft zijn eigen muziek, grauw zolang het land grauw is en weer vol als je het bevrijd hebt, en elke veldbaas zijn eigen deuntje. "
        "Heel ver weg maalt iets, langzaam, de hele tijd, als een molensteen."
        + (" Muziekschijven voor thuis: " + ", ".join(ESC(s[0]) for s in schijven) + "." if schijven else ""))))
    return "".join(uit)
