# Zone 8 Het Ridderrijk, slice wezens (branch 120-z8-wezens)

## Wat er is
- **10 wezens** `guhs:vr_z8_mob_*`: piekenier, schilddrager, plopschutter, trommelaar (KNECHT), bokje, stekelvark, everzwijn, meeuw, mol (ONTVADST),
  harnasje (HARNAS). Java `zone8/wezens/mob/{Z8Wezen,Knechten,Dieren}`. Elk met een eigen aanval met aankondiging, een tip en zinnen bij het opvrolijken
  (VERHAAL 13b, plus een paar in dezelfde toon; in stukjes boven zijn hoofd: `vadsrijk.z8wezens.afloop.<naam>.<n>.<deel>`).
  - Piekenier prikt altijd net NAAST je (strook); Schilddrager: van voren 35 % schade, van achteren alles; Plopboogschutter houdt afstand, je plakt;
    Trommelaar: andere knechten binnen 12 blokken lopen sneller zolang hij vecht; Bokje neemt een aanloop (mis = sterretjes); Stekelvark: kring; Everzwijn:
    aanloop + modder; Meeuw: duik + roept vrienden; Mol: onder de grond door; Harnasje: zwaai, en soms buigt hij ("Na u") en doet dan niets.
- **Modellen** = de goedgekeurde conceptmodellen, ingepakt (elk vlak een keer, kleurenpalet: ruim de helft kleiner), onder 100 doosjes (stekelvark: elke vierde
  stekel eruit). Knecht: het harnas op eigen bones (`p_*`); in zijn `_blij`-model (de vlucht) valt het af en zie je gestreept
  ondergoed en sokken, de veel te grote helm blijft op en draait (hij rent blind). Niets roze: niemand ziet een Mika voor de finale (test `geenRoze`). Alle wezens hebben
  twee modellen met dezelfde bones (grijs / `_blij`), de renderer wisselt bij de plof. Generator: `tools/features/vadsrijk_z8wezens.py`; leest
  `renders-ridders/wezens/_bron/modellen` (buiten de repo; ontbreekt die map, dan blijven modellen en texturen staan). Andere map: `GUHS_Z8_MODELLEN`.
- **Hofnar Donker** (vierde mol) is nieuw: `renders-ridders/wezens/_bron/g_hofnar.py` -> `modellen/orde_mol_hofnar`.
- **Spawners** `z8wezens:z8w_*#<soort>` en 8 genaamde leiders `z8wezens:leider_*` (`Z8WezensPlekken`, plekken hangen aan `Z8WereldPlekken`-id's + afstand, schuiven dus mee).
  Elk wezen alleen op zijn eigen bodem (gras/bosgrond, zand, akker, ruinesteen): nooit op daken, takken, tribunes, bruggen of banen. Dit vervangt `grot(minY,maxY)`
  uit de opdracht: daarvoor bestaan de hoogtes nog niet, en de bodemregel geldt op elke hoogte.
- **Buit** `z8wezens:<naam>` (+ `_elite`): drie klassesets (Beer = Ridder, Hert = Jager, Zwaan = Magier, 6 delen, plaatharnas in ordekleuren), 5 sieraden, 6 wapens
  (een per specialisatie), de kristallen van zone 7. `z8wezens:kroonwacht` (kerker, 6) en `z8sets:toernooi` (veldbazen, 4). Ongeveer 8 % boven zone 7.
- **5 huisdieren** (quests geven ze: `z8_huisdier:<id>`), elk met een altijd-bonus.
- **Figuren**: `client/Z8NpcRenderer` geeft een NPC-guh zijn eigen GeckoLib-model op zijn id (naamsleutel): z8_bram, z8_odette, z8_loof, z8_graafgraaf, z8_kluit,
  z8_rechtdoor, z8_donker, en ook z8_brie, z8_brie_na, z8_streng (masker), z8_streng_na, z8_elf (helm op). Met eigen `animation.guh.*` (idle, lopen, zitten, zwaaien, dansen, ...). Kleren worden dan niet
  getekend. De `maat` van de NpcDef is alleen het klikvak: advies in `Z8WezensCommando.FIGUREN`.

## Getallen
HP = basis (25..40) x (1 + 0,3/lv) x MobBalans.leven x hoog (1.11.1, `hogeZone()`), klap = basis (5,4..6,6) x (1 + 0,22/lv): zelfde kromme en zelfde basis als zone 6/7. LevelKloof geldt
vanzelf (continent). Levels per gebied uit Z8WereldPlekken: hertenbos 74-76, velden en kust 76-78, jachtbos en kroonheuvel 78-80, dassenland 80-82; leiders +1.

## Testen
`bash guhs_vw_tools/gradle_slot.sh <wt> runGameTestServer -Pgt=Z8WezensGameTests,Z8Contract,VadsrijkQuestWezens,VadsrijkBeestjes --offline`
`elkeWezenQuestKan` controleert de tabel van VERHAAL 13b EN wat quests_z8.json echt vraagt (nu nog leeg).

## Spiekregels
`/guhs vadsrijk z8wezens alle` (rij), `blij` (vrolijk op), `figuren` (leiders, mollen, Das), `spawn <soort> [lv] [elite]`, `tp <plek>`, `set beer|hert|zwaan|toernooi|kroonwacht`, `wapens`,
`sieraden`, `huisdieren`, `plekken`, `spawners`, `opruimen`.

## Nog open / zwak
- De Plopboogschutter (helm achterstevoren) en de Schilddrager laten in het goedgekeurde concept OOK in het harnas al een bloot roze gezicht zien; dat is zo gelaten.
- Plekken zijn voorlopig tot wereld de kaart levert; dan `plekken`-test opnieuw en in de client kijken of er overal genoeg vloer is.
- Het Dassenjong wordt niet viezer naarmate hij langer meeloopt (er is een vast vies model).
- De grauwe medaille valt als deeltjes (ijzerklompje), niet als los medailletje.
- Wegen: "niet binnen 5 van een pad" is kern (`Spawners.PADEN`); wereld moet de wegen van zone 8 registreren.
