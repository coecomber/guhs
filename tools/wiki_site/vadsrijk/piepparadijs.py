"""
1.12 Het Piep Paradijs: its own page (zones/piepparadijs.html). The place is hidden in the game, so on the site it is behind the
spoiler step "Het continent" (data-zone=6) AND every part of the page behind its own spoiler click. The quests and NPCs "pp_*" are
only here: not in the lists of a zone, not on the map, not in the search (bron.py leaves them out).
"""
import json
import os

from .pages import ESC, t, p
from . import stijl

PAD = "zones/piepparadijs.html"


def is_pp(xid):
    return str(xid or "").startswith("pp_")


def _lees(b, *pad):
    p_ = os.path.join(b.root, "src", "main", "resources", *pad)
    if not os.path.exists(p_):
        return {}
    with open(p_, encoding="utf-8") as f:
        return json.load(f)


def _spoiler(kop_en, kop, inner):
    return f'<details class="spoiler geheim"><summary>{t(kop_en, kop)}</summary>{inner}</details>'


def pagina(b):
    """Writes the page when the continent is published up to Vadswatt."""
    nl = _lees(b, "assets", "guhs", "lang", "nl_nl.json")
    qs = _lees(b, "data", "guhs", "vadsrijk", "npc", "quests_pp.json").get("quests", [])
    if not qs or b.open_zones < 7:
        return

    def tekst(k, alt=""):
        return ESC(nl.get(k, alt))

    def naam(n):
        return tekst("vadsrijk.npc.naam." + n, n)
    rij = ""
    for q in qs:
        k = f"vadsrijk.npc.q.{q['id']}."
        doelen = "".join(f"<li>{tekst(k + f'doel.{i}')}" + (f" ({d['n']}x)" if d["n"] > 1 else "") + "</li>" for i, d in enumerate(q["doelen"]))
        bel = q["beloning"]
        m = bel["munten"]
        munt = " ".join(x for x in (f"{m // 10000} goud" if m >= 10000 else "", f"{m // 100 % 100} zilver" if m // 100 % 100 else "") if x)
        extra = {"pp_huisdier": t("a pet", "een huisdier"), "pp_rijdier": t("a mount", "een rijdier")}.get(q["actie_klaar"].split(":")[0], "")
        na = ", ".join(tekst(f"vadsrijk.npc.q.{x}.titel") for x in q["na"])
        rij += (f'<details class="spoiler boekrij"><summary>{tekst(k + "titel")} <span class="muted">{naam(q["gever"])}</span></summary>'
                f'<p>{tekst(k + "tekst")}</p><ol>{doelen}</ol>'
                f'<p><b>{t("Where", "Waar")}:</b> {tekst("vadsrijk.npc.plek.npc." + q["gever"])}</p>'
                + (f'<p><b>{t("After", "Na")}:</b> {na}</p>' if na else "")
                + f'<p><b>{t("Reward", "Beloning")}:</b> {bel["xp"]} xp, {munt}' + (f", {extra}" if extra else "") + "</p></details>")
    npcs = sorted((k[len("vadsrijk.npc.naam."):] for k in nl if k.startswith("vadsrijk.npc.naam.pp_") and not k.endswith(".pp_verrekijker")))   # (he stands outside, by the entrance: nowhere on the site)
    bew = "".join(f'<li><b>{naam(n)}</b>: {tekst("vadsrijk.npc.plek.npc." + n)}</li>' for n in npcs)
    Z = "vadsrijk.pp_leven."
    geh = "".join(f'<li>{tekst(Z + "plek." + i)} <span class="muted">({tekst(Z + "hint." + i)})</span></li>'
                  for i in ("pp_sluierval_grotje", "pp_bellendraaknest", "pp_theetuin"))
    doen = "".join(f'<li>{tekst(Z + "doen." + i)} <span class="muted">({tekst(Z + "doen." + i + ".hint")})</span></li>'
                   for i in ("koortje", "plukken", "vissen", "honing", "fruit"))
    vriend = "".join(f'<li>{ESC(v)}</li>' for k, v in nl.items() if k.startswith("vadsrijk.pp_wezens.soort."))
    plek = "".join(f"<li>{ESC(v)}</li>" for k, v in nl.items() if k.startswith(Z + "plek.pp_") and k[len(Z + "plek."):] not in
                   ("pp_sluierval_grotje", "pp_bellendraaknest", "pp_theetuin"))
    n = stijl.CONTINENT
    inner = p("Somewhere on the mainland there is a place without fights, without levels and without a quest to get in: whoever finds the way "
              "may stay. Everything below is a spoiler; click only what you want to know.",
              "Ergens op het vasteland ligt een plek zonder gevechten, zonder levels en zonder quest om binnen te komen: wie de weg vindt, mag "
              "blijven. Alles hieronder is een spoiler; klik alleen aan wat je wilt weten.")
    inner += _spoiler("How do you get in?", "Hoe kom je er?",
                      p("Follow the water that runs east from De Vadsstroom, to the foot of the ring of mountains. Behind the curtain of falling "
                        "water is a tunnel. Swim or walk through it.",
                        "Volg het water dat vanaf De Vadsstroom naar het oosten loopt, tot de voet van de kring van bergen. Achter het gordijn van "
                        "vallend water zit een tunnel. Zwem of loop erdoorheen."))
    inner += _spoiler("What it is", "Wat het is",
                      p("Het Piep Paradijs: an old refuge of pieppiepmuisjes, Blubs, guhs and every sweet critter. No hostile creatures, no bosses. "
                        "Picnic blankets are rest spots and travel spots (right-click), resting in a hammock or the bath gives 5 minutes of a little "
                        "speed, and the Verkenningsboek gets a page of its own.",
                        "Het Piep Paradijs: een oud toevluchtsoord van pieppiepmuisjes, Blubs, guhs en alle lieve beestjes. Geen vijandige wezens, geen "
                        "bazen. Picknickkleedjes zijn rustplek en reisplek (rechtsklik), uitrusten in een hangmat of in het bad geeft 5 minuten iets "
                        "lichtere pootjes, en je Verkenningsboek krijgt er een eigen bladzijde bij."))
    inner += _spoiler("The quests", "De questjes", rij)
    inner += _spoiler("Who lives there", "Wie er wonen", f"<ul>{bew}</ul>")
    if vriend:
        inner += _spoiler("Friends (the cuddle album)", "Vriendjes (het knuffelalbum)", f"<ul>{vriend}</ul>")
    inner += _spoiler("Spots and picnic blankets", "Plekjes en picknickkleedjes", f"<ul>{plek}</ul>")
    inner += _spoiler("Secrets", "Geheimen", f"<ul>{geh}</ul>")
    inner += _spoiler("Activities", "Activiteiten", f"<ul>{doen}</ul>")
    inner += _spoiler("100 %", "100 %",
                      p("The title Vriend van het Paradijs and Vadsmunten; the Bloemenkransje (50 %) and the Muisjesoortjes (100 %) in the Kledingkast.",
                        "De titel Vriend van het Paradijs en Vadsmunten; het Bloemenkransje (50 %) en de Muisjesoortjes (100 %) in de Kledingkast."))
    main = (f'<div class="hub">{b.hubmenu("piepparadijs")}<div><div data-zone="{n}"><h1>{t("Behind the mountains", "Achter de bergen")} '
            f'<small class="muted">{t("hidden, the continent", "verborgen, het continent")}</small></h1>{inner}</div>'
            f'<div class="verstopt-zone" data-zone="{n}">{t("This page is hidden by your spoiler setting (top right).", "Deze pagina is verborgen door je spoilerinstelling (rechtsboven).")}</div>'
            f'</div></div>')
    b.schrijf(PAD, "Achter de bergen", "Behind the mountains", main, "zones/index.html", beschrijving="Een verborgen plek op het vasteland (spoilers achter een klik).")
