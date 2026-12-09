# NOTITIES_Z11_WIKI: zone 11 Het Keizerrijk op guhs.nl/vadsrijk (slice wiki, 126-z11-wiki)

## HERVATTEN
- **Klaar:** alles hieronder; runtime dump opnieuw (VadsrijkWeb 6/6, `guhs_vw_tools/z11wiki/web1.log`), nevel_java.json opnieuw gedumpt (gelijk: OK),
  kaart opnieuw gebakken (`z11wiki/kaart1.log`), vadsrijk-site 9/10/11 gebouwd + zone1check --release: 0 lekken, 0 dode links.
- **2026-12-09 middag:** final 126-z11 (f9cd075d2) gemerged (lang via lang3.py: 7 sleutels erbij), de drie afwerking-cosmetica
  (Precies Passend Kroontje = finale, Grijphaakje + Sokjes = raid) van de site (`Z11_KLEDING_WEG`, NOOIT_11), dump opnieuw (`z11wiki/web2.log`, 6/6),
  kaart opnieuw (tegels gelijk), checks 9/10/11 opnieuw: 0 lekken, 0 dode links. Gevonden en gerepareerd: twee regexen hadden een backspace-teken
  in plaats van `` (mijn Z11_WEG en de prestaties-regel van zone 10 in poort.py; een heredoc slikt `\`).
- **Bezig:** niets. Uitslag: vadsrijk 9 = 1619 pagina's, 10 = 1795, 11 = 1949; elk 0 dode links, zone1check --release 0 tekst-/naam-/kaart-/onthullingslekken.
  Hoofdwiki (make_wiki_site --no-landing): 9 = 5022 pagina's (437 weg), 10 = 5241 (218 weg), 11 = 0 dode links (68 weg); tekstcheck 0 lekken,
  onthulling.lek 0 (de kaartcheck van zone1check hoort niet bij de hoofdwiki: geen data/kaart.js, die crasht daar, zoals bij zone 10).
- **Volgende:** als de integrator het zegt: `126-z11` opnieuw mergen (afwerking: cosmetica + 2 zone-10-portalen, finale: muziek), dan dump opnieuw
  (VadsrijkWeb), kaart.py, en de checks 9/10/11 opnieuw (commando's hieronder).
- **Checks:** `python tools/make_vadsrijk_site.py --open-zones N --out site_build/rN` en `python tools/wiki_site/vadsrijk/zone1check.py --release
  --open-zones N --dir site_build/rN` (N = 9, 10, 11; ~4 min samen, parallel kan).
- **Verzoeken:** geen.

## Opdracht
Wiki voor zone 11 achter `--open-zones 11` (zone 10 blijft op 10, live is 9); spoilerregel BOUWPLAN11 10 / VERHAAL11: niets van hq14+ op de site
(de Keizer als katje, de Kinderbriefjes, de finale, de onthulling van de raid); de wiki toont Het Keizerrijk tot en met De Duimpoort.
Niets publiceren (geen push, geen gh-pages).

## Wat erin zit
- `bron.py`: zone 11 in ZONES (lv 92-100, hub Zuchtdorp, ring `zone11_keizerrijk`), voorvoegsels `zone11_` / `z11wezens` (nooit `z11_`: zone 1's
  `z11_slijmgel`), veldbazen kudde / grote_pomp / stempelkolos, plekken uit `PL/*.json` (`z11_plekken`, volgorde als Z11WereldPlekken), kampvuren,
  uitkijkpunten (tot De Duimpoort), terugportalen, huisdieren/rijdieren zone 11, wezens/loot/recepten/kleding met `zone11_`.
- `vindplekken.py`: `_z11_statics` (Z11VerhaalPlekken in Python: verhaal.json anker + verschuiving, een land-id wint), schatten + vondsten
  (feestgoed, rapportblad, roze krijt), meld-doelen wijzen naar hun plekken (verhaal.json "meld").
- `onthulling.py`: de zone-11-regel. `_z11_weg` haalt alles van hq14+ uit de data (quests hq14..18, r4_1/2/4/5/6, r3_10 (Kinderbriefjes),
  na_1..4; npc's van het hof/de raid/de finale; gebieden burcht/schaal/poortkamer/kazerne/laatste_trede/vingerwacht; raid-/finale-items,
  Vingerwacht-buit, briefjes, pluiskoek; Roze Maantje, Avondroze; gidsbladzijden burcht/lege schaal/vleugels; kaartpunten en boekrijen).
  `Z11_WEG` = woorden die een zone-11-tekst niet mag zeggen (regel wordt neutraal). Een zone-11-questpagina mag achter zijn spoilers alleen
  echte tekst tonen die een zone-8-onthulling noemt, nooit iets van hq14+. `NOOIT_11` = woorden die NERGENS op de site mogen staan, ook niet
  achter een klik (zone1check --release grept de ruwe bestanden).
- `nevel.py`: `kaartdiepte(n)`: met n < 11 is heel `inKeizer` DICHT (zoals altijd), vanaf 11 alleen een harde schijf r < 140 om het midden van
  de Schaal (de burcht van binnen, de Schaal en wat eromheen ligt; De Duimpoort op r ~150 blijft zichtbaar).
- `kaart.py`: MAX_ZONE 11 (mist_10), zone-11-omtrek = Z11-doos EN inKeizer (zone 10 zonder inKeizer), ronde gebieden als cirkel, geen ringen/muren
  en niets van hq14+. `poort._tegels_continent`: harde rand rond DICHT ook op lage zooms.
- `poort.py`: MAX_ZONE 11, vertaal-sleutels per zonenummer, OOK_VANAF (Het Keizerrijk 6, Burcht Nooitgenoeg 5, Lege Schaal 5, Vingers 5, De Uitmond 10).
- `pages.py`: kopband zone 11 (`docs/wiki/vadsrijk_kop_zone11.webp`, uit renders-keizerrijk/ring1_dorpen_na), "elf zones", hubmenu
  ("Het Keizerrijk komt later" alleen zolang 11 dicht is; geen "Zone 12" meer), `keizerrijk.py` kaartjes (ringen/muren, Uitgeholden, spellen,
  rijdieren + buizennet, huisdieren, muziek).
- `stijl.py`: --zone11 kleur + badge. `ambachtgids.py`: Zone11Haken. `blokuitleg.py`: vr_zone11_decor, vr_zone11_potjes, vr_zone11_spel_stempelrek
  (de spelblokken en de offerschaal hadden al een tekst van spelen/land4).

## Besloten zonder vraag
- De raid Het Hof van Nooitgenoeg staat helemaal niet op de site (ook geen spoilerkaartje zoals zone 8): hij komt na hq16, de regel zegt niets van hq14+.
- De Vingerwacht (veldbaas ring IV, r4_1 na hq14) niet op de site; de Grijpkazerne niet (hq15). De Hongertrappen, Kamp Laatste Tree en De Duimpoort wel.
- "Uit Nooitgenoeg" (na_4, vijf brieven) niet: twee brieven liggen in de kazerne en op het troonbalkon.
- r3_10_brievenbus (de Kinderbriefjes) niet.
- Hubmenu: geen "Zone 12 komt later" meer (het continent is af met zone 11).
- Het Spinhol (geheim op de trap: het spinnen van heel dichtbij) niet: het verklapt de kat. "Aanvraag Nummer Een" (hq10) wel, zonder tekst.
- De gegrepen guhs (figuur, hq15) niet, ook niet op de hoofdwiki; de zone-trofee "Vol Schaaltje" niet op de hoofdwiki (de naam verklapt de finale).
- Hofschrijver Krabbel: geen NPC-pagina op guhs.nl/vadsrijk (al zijn quests zijn hq17+); op de hoofdwiki alleen zijn naampagina (hq11 noemt hem).
- De kaart: de schijf r < 140 rond de Schaal is leeg (de pagina toont daar de zeekleur/mist); De Duimpoort (r ~150) en de buitenkant van de burcht blijven zichtbaar.
- Veldbazenset: een gedeelde tabel van alle vier de veldbazen; de Steenlaarzen blijven (ook al valt hij ook bij De Vingerwacht).
- Patchnotes: niet geschreven (geen 1.13-concept in docs/patchnotes); wie ze schrijft: alles over zone 10/11 achter `:::spoiler`.
