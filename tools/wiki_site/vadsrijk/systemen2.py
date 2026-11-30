"""
U-SITE: the systems of the night round (1.10.0) on guhs.nl/vadsrijk: Ambachten (t-ambacht), Puzzels (t-puzzels), the Kledingkast
(t-kleding), Karakters + spelmodi (t-karakter) and Uitrusting 2.0 (t-items). Data where the game has it (bron.py: recipes, puzzles,
cosmetics), otherwise short player-facing prose from the slices' cheat sheets. Never a puzzle solution or a secret's spot.
"""
from .pages import ESC, t, p, feiten, spoiler, tel_rijen, zbadge, znr

KAARTEN = [
    ("../ambachten/index.html", "Crafts", "Ambachten", "Gathering, fishing, smithing and cooking: spots, recipes and advice for your levels.",
     "Verzamelen, vissen, smeden en koken: plekken, recepten en advies voor jouw niveaus."),
    ("uitrusting.html", "Gear 2.0", "Uitrusting 2.0", "New slots, clear stats, heirlooms and the smith's safety nets.",
     "Nieuwe vakken, duidelijke stats, erfstukken en de vangnetten van de smid."),
    ("karakters.html", "Characters and game modes", "Karakters en spelmodi", "Up to 3 knights per account; Eénvads and Knuffelmodus.",
     "Tot 3 ridders per account; Eénvads en Knuffelmodus."),
    ("kledingkast.html", "Wardrobe", "Kledingkast", "Wings, capes, hats, name colours and cheer-up effects.",
     "Vleugels, capes, hoofddingen, naamkleuren en opvrolijk-effecten."),
    ("puzzels.html", "Puzzles and secrets", "Puzzels en geheimpjes", "22 puzzles near the campfires, each with a reward.",
     "22 puzzels bij de kampvuren, elk met een beloning."),
]

SOORT_KLEDING = {"vleugel": ("Wings", "Vleugels"), "kaap": ("Capes", "Capes"), "accessoire": ("Head things", "Hoofddingen"),
                 "naamkleur": ("Name colours", "Naamkleuren"), "verf": ("Paint (wings + head thing)", "Verf (vleugels + hoofdding)"),
                 "plof": ("Cheer-up effects", "Opvrolijk-effecten"), "spoor": ("Trails", "Sporen"), "aura": ("Auras", "Aura's")}
AMBACHT_EN = {"verzamelen": "Gathering", "vissen": "Fishing", "smeden": "Smithing", "koken": "Cooking"}
UIT_EN = {"eten": ("Dish", "Gerecht"), "drank": ("Potion", "Drankje"), "item": ("Potion", "Drankje"), "sieraad": ("Maatwerk jewellery", "Maatwerk-sieraad"),
          "meester": ("Masterwork jewellery", "Meesterwerk"), "verhaal": ("Story item", "Verhaalvoorwerp"),
          "slijp": ("Cut crystals", "Kristal slijpen"), "kern": ("Boss core", "Bazenkern"), "post": ("Decoration (sent home)", "Versiering (naar huis)")}


def tabel(koppen, rijen, klasse="data"):
    return ('<div class="tscroll"><table class="' + klasse + '"><thead><tr>' + "".join(f"<th{' class=num' if n else ''}>{k}</th>" for k, n in koppen)
            + "</tr></thead><tbody>" + "".join(rijen) + "</tbody></table></div>")


def alles(b):
    ambachten(b)
    uitrusting(b)
    karakters(b)
    kledingkast(b)
    puzzels(b)


def ambachten(b):
    """113-wiki: the crafts live on ambachten/index.html now (one page with tabs); the old address stays as a forward, so links keep working."""
    P = "systemen/ambachten.html"
    doel = "../ambachten/index.html"
    main = (f'<h1>{t("Crafts", "Ambachten")}</h1><p class="lead">{t("The crafts have their own page now: spots, recipes, every position and advice for your levels.", "De ambachten hebben nu een eigen pagina: plekken, recepten, alle posities en advies voor jouw niveaus.")}</p>'
            f'<p><a class="knop" href="{doel}">{t("To the Crafts page", "Naar de Ambachten-pagina")}</a></p>')
    b.schrijf(P, "Ambachten", "Crafts", main, "systemen/index.html", head=f'<meta http-equiv="refresh" content="0; url={doel}"><link rel="canonical" href="{doel}">',
              script=f"<script>location.replace('{doel}'+location.hash);</script>", beschrijving="De ambachten staan nu op de Ambachten-pagina.")


def uitrusting(b):
    P = "systemen/uitrusting.html"
    main = f"""<h1>{t("Gear 2.0", "Uitrusting 2.0")}</h1>
<h2>{t("New slots", "Nieuwe vakken")}</h2>
{p("Next to your inventory (E) is a column of 7 slots: Ring, Ring 2, Necklace, Earring, Bracelet, Gloves, Cape. Shift-click a piece or right-click it in your hand. They only count inside the Vadsrijk. Bracelets/earrings give 70% of a ring's numbers, gloves and capes 60%. Set gloves and capes count as a set piece.",
   "Naast je inventaris (E) staat een kolom van 7 vakjes: Ring, Ring 2, Ketting, Oorbel, Armband, Handschoenen, Cape. Shift+klik een stuk of rechtsklik het in je hand. Ze tellen alleen in het Vadsrijk. Armbanden/oorbellen geven 70% van een ring, handschoenen en capes 60%. Set-handschoenen en -capes tellen als setstuk.")}
<h2>{t("Clear stats + 4 new ones", "Duidelijke stats + 4 nieuwe")}</h2>
{p("Every line on gear reads like plain Dutch, e.g. +3 Kracht (schade van dichtbij). New: Ignore defence % (max 50%), Damage against bosses %, Vads per hit, and Chance on effect % (your element puts its status: fire = Burning, nature = Spored, water = Sticky, pink = briefly Stunned; max 40%). They only roll on weapons, jewellery, gloves and capes.",
   "Elke regel op uitrusting is gewoon te lezen, bijv. +3 Kracht (schade van dichtbij). Nieuw: Verdediging negeren % (max 50%), Schade tegen bazen %, Leven per treffer, en Kans op effect % (je element zet zijn status: vuur = Brandend, natuur = Gesporen, water = Plakkerig, roze = kort Verdoofd; max 40%). Ze vallen alleen op wapens, sieraden, handschoenen en capes.")}
<h2>{t("The smith", "De smid")}</h2>
<ul>
<li>{t("Tabs: Stars, Bonuses, Grow, Overvads. Every star shows its chance, risk, price and what changes.", "Tabs: Sterren, Bonussen, Groeien, Overvadsen. Elke ster toont de kans, het risico, de prijs en wat er verandert.")}</li>
<li>{t("Patience: every failed star gives +5% on the next (up to star 7).", "Geduld: elke mislukte ster geeft +5% op de volgende (tot ster 7).")}</li>
<li>{t("Knuffeltalisman: protects a star once when it would be lost.", "Knuffeltalisman: beschermt één keer een ster die je anders kwijt zou raken.")}</li>
<li>{t("Polish: a new value for one bonus within its range (it can also go down!).", "Polijsten: een nieuwe waarde voor één bonus binnen zijn bereik (kan ook lager!).")}</li>
</ul>
<h2>{t("Old gear: sell or salvage (1.10.1)", "Oude spullen: verkopen of ontmantelen (1.10.1)")}</h2>
{p("Every gear tooltip says whether it is worse or better than what you wear (with the biggest difference), its shop value and what salvaging gives. Salvage at the smith, with the ⚒ button next to your inventory, or with 'Salvage all worse' in a shop. Press L in your inventory to lock a piece: locked pieces are never sold, salvaged or traded. Worn pieces and survival items are never touched; blue and better asks first.",
   "Elke tooltip zegt of iets slechter of beter is dan wat je draagt (met het grootste verschil), wat het in de winkel oplevert en wat ontmantelen geeft. Ontmantel bij de smid, met de ⚒-knop naast je inventaris, of met 'Ontmantel alle slechtere' in een winkel. Druk op L in je inventaris om iets op slot te zetten: dat wordt nooit verkocht, ontmanteld of verhandeld. Wat je draagt en survival-spullen blijven altijd; blauw en beter vraagt het eerst.")}
<div class="tscroll"><table class="data"><thead><tr><th>{t("Rarity", "Zeldzaamheid")}</th><th>{t("Salvages into", "Ontmantelt tot")}</th><th class="num">{t("Amount", "Aantal")}</th></tr></thead><tbody>
<tr><td>{t("Common (gray)", "Gewoon (grijs)")}</td><td>{t("Smithing Dust", "Smeedstofje")}</td><td class="num">2 + {t("level", "level")}/20</td></tr>
<tr><td>{t("Uncommon (green)", "Ongewoon (groen)")}</td><td>{t("Smithing Splinter", "Smeedsplinter")}</td><td class="num">1 + {t("level", "level")}/20</td></tr>
<tr><td>{t("Rare (blue)", "Zeldzaam (blauw)")}</td><td>{t("Smithing Crystal", "Smeedkristal")}</td><td class="num">1 + {t("level", "level")}/25</td></tr>
<tr><td>{t("Epic (purple)", "Episch (paars)")}</td><td>{t("Smithing Crystal", "Smeedkristal")}</td><td class="num">2 + {t("level", "level")}/25</td></tr>
<tr><td>{t("Legendary (orange)", "Legendarisch (oranje)")}</td><td>{t("Smithing Crystal", "Smeedkristal")}</td><td class="num">4 + {t("level", "level")}/25</td></tr>
<tr><td>{t("Guhvine (pink)", "Guhddelijk (roze)")}</td><td>{t("Smithing Crystal", "Smeedkristal")}</td><td class="num">8 + {t("level", "level")}/25</td></tr>
</tbody></table></div>
<p class="muted">{t("Plus 1 per 2 stars on the piece.", "Plus 1 per 2 sterren op het stuk.")}</p>
<ul>
<li>{t("At the smith (Tidy up): 3 Smithing Dust = 1 Upgrade Pebble; 1 Smithing Splinter = 1 Upgrade Pebble or 1 Fluff Thread; 2 Smithing Crystals = 1 Glitter Grit (crafts); 3 Smithing Crystals = 1 Reroll Nibble.", "Bij de smid (Opruimen): 3 Smeedstofjes = 1 Verbetersteentje; 1 Smeedsplinter = 1 Verbetersteentje of 1 Pluisdraad; 2 Smeedkristallen = 1 Glinstergruis (ambachten); 3 Smeedkristallen = 1 Herrolknabbel.")}</li>
<li>{t("'Sell all worse' / 'Salvage all worse' (shops and the smith): only bag pieces worse than what you wear in that slot, unlocked, without stars or crystals; a window lists the counts first. 'Sell all gray' stays.", "'Verkoop alle slechtere' / 'Ontmantel alle slechtere' (winkels en de smid): alleen stukken in je tas die slechter zijn dan wat je in dat vak draagt, niet op slot, zonder sterren of kristallen; eerst toont een venster de aantallen. 'Verkoop alle grijze' blijft.")}</li>
<li>{t("Knuffelkamp: Cook Crispycrust has a camp shop, Sergeant Fluffball a camp smithy (tutorial step 'Tidy Up').", "Knuffelkamp: Kok Knapperkorst heeft een kampwinkeltje, Sergeant Pluizebol een kampsmidse (tutorialstap 'Opruimen').")}</li>
</ul>
<h2>{t("Heirlooms", "Erfstukken")}</h2>
<ul>
<li>{t("Trusted: gear you wear earns item xp (elite 3, boss 15) up to Trusted 5, with a little more base stats per level.", "Vertrouwd: wat je draagt krijgt item-xp (elite 3, baas 15) tot Vertrouwd 5, met per niveau wat meer basisstats.")}</li>
<li>{t("Grow: a Trusted 5 Legendary grows 10 levels (twice), a Guhddelijk always (up to level 50). Groeipluis drops from every boss.", "Doorgroeien: een Legendarisch stuk op Vertrouwd 5 groeit 10 levels (2x), een Guhddelijk altijd (tot level 50). Groeipluis valt bij elke baas.")}</li>
<li>{t("Overvads: move one bonus from an old piece onto your favourite (the old piece is used up; 15% chance on a slightly lower value).", "Overvadsen: zet één bonus van een oud stuk op je lievelingsstuk (het oude stuk verdwijnt; 15% kans op een iets lagere waarde).")}</li>
</ul>
<h2>{t("Potion belt", "Drankjesriem")}</h2>
{p("Three belt slots for potions: Alt+1 / Alt+2 / Alt+3 drinks one without switching your hotbar.", "Drie riemvakjes voor drankjes: Alt+1 / Alt+2 / Alt+3 drinkt er een zonder van hotbarvakje te wisselen.")}
<p><a href="../items/index.html">{t("Item database", "Itemdatabase")}</a> &middot; <a href="sets.html">Sets</a> &middot; <a href="kristallen.html">{t("Rarities, stars and crystals", "Zeldzaamheid, sterren en kristallen")}</a></p>"""
    b.schrijf(P, "Uitrusting 2.0", "Gear 2.0", main, "systemen/index.html", beschrijving="Nieuwe vakken, stats, erfstukken en de smid in Het Vadsrijk.")


def karakters(b):
    P = "systemen/karakters.html"
    main = f"""<h1>{t("Characters and game modes", "Karakters en spelmodi")}</h1>
{p("You can have up to 3 knights per account. Each knight has their own levels, class levels, skill trees, Vadsrijk inventory, quests, story films, Exploration book, campfire and Vadsmunten.",
   "Je hebt tot 3 ridders per account. Elke ridder heeft eigen levels, klasse-levels, skillbomen, Vadsrijk-inventaris, quests, verhaalfilmpjes, Verkenningsboek, kampvuur en Vadsmunten.")}
{p("Shared by all your knights: mounts (with their levels), pets, titles, the Wardrobe, the bank and the material bag.",
   "Gedeeld door al je ridders: rijdieren (met hun levels), huisdieren, titels, de Kledingkast, de bank en de materiaaltas.")}
<h2>{t("Switching", "Wisselen")}</h2>
{p("Talk to the Grootmeester (order temple in Zwamzoet), the Rekruteerder (Knuffelkamp) or a camp guard at a campfire: “I want to play another knight”. Switching works in a town, within 8 blocks of a campfire, or in the first minute after you arrive; not in a boss fight.",
   "Praat met de Grootmeester (ordetempel Zwamzoet), de Rekruteerder (Knuffelkamp) of een kampwacht bij een kampvuur: “Ik wil een andere ridder spelen”. Wisselen kan in een stad, binnen 8 blokken van een kampvuur, of in de eerste minuut na binnenkomst; niet in een baasgevecht.")}
<h2>{t("Game modes", "Spelmodi")}</h2>
<div class="grid">
<div class="kaartje"><h3>{t("Normal", "Normaal")}</h3><p>{t("As always.", "Zoals altijd.")}</p></div>
<div class="kaartje"><h3>Eénvads &#10084;</h3><p>{t("One life: faint OUTSIDE a town and your knight retires. Not deleted: a statue in the Rustende Ridders hall in Zwamzoet, then plays on as Normal with a golden star. While alive: +10% xp.",
  "Eén leven: flauwvallen BUITEN een stad = je ridder gaat met pensioen. Niet gewist: een standbeeld in de Rustende Ridders-zaal in Zwamzoet, daarna speelt hij verder als Normaal met een gouden sterretje. Zolang hij leeft: +10% xp.")}</p></div>
<div class="kaartje"><h3>{t("Cuddle mode", "Knuffelmodus")} &#9729;</h3><p>{t("Creatures do half damage to you; you get 10% less xp.", "Monsters doen maar de helft schade bij jou; je krijgt 10% minder xp.")}</p></div>
</div>
{p("You choose the mode when you make the knight; later it can only become EASIER.", "Je kiest de modus bij het maken; later kan het alleen MAKKELIJKER.")}"""
    b.schrijf(P, "Karakters en spelmodi", "Characters and game modes", main, "systemen/index.html", beschrijving="Tot 3 ridders per account en de spelmodi van Het Vadsrijk.")


def kledingkast(b):
    P = "systemen/kledingkast.html"
    k = b.d.get("kleding") or {}
    per = {}
    for d in k.get("dingen", []):
        per.setdefault(d["soort"], []).append(d)
    blok = ""
    for s, (en, nl) in SOORT_KLEDING.items():
        if s not in per:
            continue
        rijen = [f'<tr data-zone="{max(znr(d.get("zone")), b.tekst_zone(d["naam"], d["bron"] or ""))}"><td>{ESC(d["naam"])}</td><td>{spoiler("<p>" + ESC(d["bron"]) + "</p>", "How to get it", "Hoe krijg je het") if d["bron"] else ""}</td></tr>' for d in per[s]]
        blok += f'<h3 id="{s}">{t(en, nl)} <small class="muted">({tel_rijen(rijen)})</small></h3>' + tabel([(t("Name", "Naam"), 0), (t("How", "Hoe"), 0)], rijen)
    kr = "".join(f"<li>{ESC(v)}</li>" for kk, v in k.get("krachten", {}).items() if kk != "alleen_rijk")
    main = f"""<h1>{t("Wardrobe", "Kledingkast")}</h1>
<p class="lead">{t("Key O (everywhere, also at home), or a tailor. Everything is per ACCOUNT: what you unlock stays for all your knights. Looks only: no combat stats.",
                   "Toets O (overal, ook thuis), of bij een kleermaker. Alles is per ACCOUNT: wat je ontgrendelt blijft voor al je ridders. Alleen uiterlijk: geen gevechtsstats.")}</p>
<h2>{t("Wings and gliding", "Vleugels en zweven")}</h2>
{p("In the Vadsrijk: jump off something high and HOLD space: you sink very slowly (never up), no fall damage. Not in boss arenas and dungeons. Every pair of wings has one movement trick:",
   "In het Vadsrijk: spring van iets hoogs en HOUD spatie ingedrukt: je zakt heel langzaam (nooit omhoog), geen valschade. Niet in bazen-arena's en kerkers. Elk paar vleugels heeft één beweegtrucje:")}
<ul>{kr}</ul>
{p("Armour looks (transmog): every Vadsrijk armour you ever had becomes a look, per piece, only visible inside the Vadsrijk. The effect sliders (others / own: all, less, off) sit at the bottom left.",
   "Harnas-looks (transmog): elk Vadsrijk-harnas dat je ooit had wordt een uiterlijk, per stuk, alleen zichtbaar in het Vadsrijk. De schuifjes voor effecten (anderen / eigen: alle, minder, uit) staan links onder.")}
<h2>{t("Everything in the wardrobe", "Alles in de kledingkast")}</h2>{blok}"""
    b.schrijf(P, "Kledingkast", "Wardrobe", main, "systemen/index.html", beschrijving="De Kledingkast van Het Vadsrijk: vleugels, capes, hoofddingen en effecten.")


def puzzels(b):
    P = "systemen/puzzels.html"
    pz = b.d.get("puzzels") or {}
    soorten = pz.get("soorten", {})
    lijst = pz.get("lijst", [])
    delen = ""
    for z in b.d["zones"]:
        hier = [x for x in lijst if x["zone"] == z["id"]]
        if not hier:
            continue
        geheim = sum(1 for x in hier if x["geheim"])
        rijen = []
        for x in hier:
            if x["geheim"]:
                continue
            bel = ", ".join([f'{x["munten"] / 100:g} {t("silver", "zilver")}'] if x["munten"] else []) + ((", " if x["munten"] else "") + ESC(x["ontgrendel"]) if x["ontgrendel"] else "")
            extra = (" " + t("(at night)", "('s nachts)") if x["nacht"] else "") + (f' ({x["tijd"]} s)' if x.get("tijd") else "")
            rijen.append(f'<tr><td>{ESC(x["naam"])}</td><td>{ESC(soorten.get(x["soort"], x["soort"]))}{extra}</td><td>{ESC(x["uitleg"])}</td><td>{bel}</td></tr>')
        delen += (f'<section data-zone="{z["nr"]}"><h2>{ESC(z["naam"])}</h2>'
                  + tabel([(t("Puzzle", "Puzzel"), 0), (t("Kind", "Soort"), 0), (t("What you see", "Wat je ziet"), 0), (t("Reward", "Beloning"), 0)], rijen)
                  + (f'<p class="muted">{t(f"Plus {geheim} hidden secret(s): find them yourself!", f"Plus {geheim} verstopte geheimpje(s): zoek ze zelf!")}</p>' if geheim else "")
                  + f'</section><div class="verstopt-zone" data-zone="{z["nr"]}">{t("Hidden by your spoiler setting.", "Verborgen door je spoilerinstelling.")}</div>')
    main = f"""<h1>{t("Puzzles and secrets", "Puzzels en geheimpjes")}</h1>
{p("A puzzle appears the first time you come within ~70 blocks of its spot, near a campfire or a landmark. At the bottom of your screen you always see what to do. After 3 wrong tries you get hint 1, after 6 hint 2. Solved: everyone nearby gets the reward, once per player. They are in the Exploration book (B) under Puzzels en geheimpjes and count for the zone %.",
   "Een puzzel verschijnt de eerste keer dat je binnen ~70 blokken van zijn plek komt, bij een kampvuur of een bezienswaardigheid. Onderaan je scherm staat steeds wat je moet doen. Na 3 foute pogingen krijg je tip 1, na 6 tip 2. Opgelost: iedereen in de buurt krijgt de beloning, één keer per speler. Ze staan in het Verkenningsboek (B) onder Puzzels en geheimpjes en tellen mee voor het zonepercentage.")}
<p class="note">{t("No solutions here: that is the fun. The 9 torn pages tell the legend of the Empty Bowl.", "Geen oplossingen hier: daar is de lol aan. De 9 gescheurde bladzijdes vertellen de legende van de Lege Schaal.")}</p>
{delen}"""
    b.schrijf(P, "Puzzels en geheimpjes", "Puzzles and secrets", main, "systemen/index.html", beschrijving="De puzzels en geheimpjes van Het Vadsrijk.")
