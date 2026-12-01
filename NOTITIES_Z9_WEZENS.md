# Zone 9 Het Opengeslagen Boek, slice wezens (branch 120-z9-wezens)

## Wat er is
- **7 wezens** `guhs:vr_z9_mob_*` (Java `zone9/wezens/mob/{Z9Wezen,BoekWezens}`), lv 79-86, allemaal ONTVADST-patroon: grauw en uitgegumd, opgevrolijkt komt de
  kleur terug (tweede model met dezelfde botten), zin boven zijn hoofd (`vadsrijk.z9wezens.afloop.<naam>.<n>.<deel>`). Nooit doden.
  - Doornrank: zwiep (rode kegel) + wortel (paars: vastgeplakt). Boze Kabouter: stamp; onder de helft bozer en sneller. Slaapmutswolf: gaapgolf (paars: langzaam, geen
    schade). Inktvlek: spat (rood) + vlek op je scherm (2,5 s; niet bij Instellingen > Effecten onder "Vol"). Ezelsoor: draait zijn achterste en bokt (kegel ACHTER hem).
    Zetfoutje: loopt achteruit, roept verkeerde zinnen, gooit letters (streep); tien letters (G E B S P R T Z A H), vast per wezen (UUID). Vouwvogel: vouwt zich tot
    pijl en duikt (streep); een op de acht is uit de verbrande brief (VERHAAL9 10): drie bergjes, steeds platter.
- **Modellen** = de goedgekeurde conceptmodellen, ingepakt, elk onder 100 doosjes. Generator `tools/features/vadsrijk_z9wezens.py` (leest `renders-sprookjes/_bron/npc`
  en `renders-ridders/wezens/_bron/modellen`, buiten de repo; ontbreken die, dan blijven modellen en texturen staan; `... vadsrijk_z9wezens.py tekst` = alleen iconen en teksten).
- **Draaivolgorde (figuren9):** concept = X*Y*Z, GeckoLib = Z*Y*X. `zyx` in `pak` rekent elke draai over twee of meer assen een keer om (met controle op de matrix), `anims_om` doet hetzelfde
  met de animatiesleutels (stand van het bot meegerekend, per look). De renderbladen in `guhs_vw_tools/z9_wezens_beelden` zijn in GeckoLib-volgorde getekend.
- **Spawners** `z9wezens:z9w_*#<soort>` + 6 genaamde leiders (`Z9WezensPlekken`; plekken hangen aan `Z9WereldPlekken` + afstand, schuiven dus mee met poi9). Alleen op
  papier, letters, sprietplaat en aarde; nooit op lint, hout of daken; nooit in een sprookjeskring + 4, bij De Boekenlegger of binnen 9 van een kampvuur/brug/de E.
  Gewone papierplaten (halve blokken) slaat de kern over als spawnvloer, de hele blokken ertussen niet; de sprietplaat wel.
- **Buit** `z9wezens:<naam>` (+ `_elite`): Kaft (Ridder), Vouw (Jager), Inkt (Magier) elk 6 stuks, 5 sieraden, 6 wapens; geen sets, geen kern, kristallen van zone 7. Ongeveer 6 % boven zone 8.
- **2 huisdieren** (`z9_huisdier:boekenwurmpje|schaakpionnetje`), helemaal af, met altijd-bonus via een rij in `AltijdBonus.TABEL` vanuit onze registry (deel B hoeft dus niets
  te wachten; de rijen mogen later in `AltijdBonus` zelf). Boekenwurmpje: lege hand, rechtsklik in zijn richting = hij leest een zin (`vadsrijk.z9verhaal.strook.<1..32>`), iedereen
  binnen 10 blokken leest mee in de chat; elke achtste keer eet hij een komma.
- **Veldbaas De Grote Boze Wolf** (`zone9/bazen/**`, arena `z9bazen:wolf`, lv 82, straal 13 op anker `z9_03_veldbaas`, terugkeer 20 min):
  - Wacht: zit te snuffelen, geen balk, geen schade, niemand wordt erin getrokken; rechtsklik = wakker. (Robot: `maakWakker(p)`.)
  - Fase 1 (tot 50 %): niesgolf (2 s bolle wangen, duwt weg zonder schade, drie dakstukken rollen mee 12 %), dakstuk oprapen en naar hem toe lopen (of hem aanklikken) = hij kauwt
    (verdoofd, +40 %); tijdens HAAA schiet de nies terug. Dakpannen, stamp.
  - Halverwege 6 s weg (onraakbaar), terug als oma. Fase 2 (tot 20 %): breien (rijen naalden, recht en averecht), kluwen (verstrikt; vriendje klikt op de kluwen of 6x klikken), dutje
    (5,5 s; echt slaan = knuffel van 2 tellen, niemand = hij schrikt wakker: verdoofd, +40 %).
  - Fase 3: kleine niesjes, zakdoekveld (blauw; iemand erin = TOEOEOET, verdoofd, +40 %; niemand = 10 %). Geen mechaniek is nodig om verder te komen, een fase wordt nooit overgeslagen.
  - Opgevrolijkt: zit 16 s met sjaal en soep; melding `z9:wolf`. Buit: zone-9-stuk voor je klasse, 4 Legendarisch + 1 Guhddelijk, trofee; bij elk opvrolijken actie `z9_sier:zakdoek` (spullen: per post, een keer per account).

## Testen
`bash guhs_vw_tools/gradle_slot.sh <wt> kaartPak runGameTestServer --offline -Pgt=Z9WezensGameTests,Z9WolfGameTests,Z9Contract,Z8Contract`

## Spiekregels
- `/guhs vadsrijk z9wezens alle` (rij), `blij`, `spawn <soort> [lv] [elite]`, `tp <plek>`, `set kaft|vouw|inkt`, `wapens`, `sieraden`, `huisdieren`, `vlek`, `plekken`, `spawners`, `opruimen`
- `/guhs vadsrijk z9bazen naar`, `wakker`, `nies`, `dak`, `stamp`, `brei`, `kluwen`, `dutje`, `zakdoek`, `fase`, `blij`, `zet` (losse), `reset`, `meld`, `info`
