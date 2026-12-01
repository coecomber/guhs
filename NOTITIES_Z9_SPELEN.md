# Z9 spelen, deel A (branch 120-z9-spelen)

Alles in `zone9/spelen/**`, TF `vadsrijk_z9spelen.py` + `_tekst.py`, `TV/zone9/{schaakkeur,spelplek9}.py` + `spelankers.json`, data `vadsrijk_z9/schaak.json`.

## Kern
- `kern/Z9Taak` = een spel van een speler (eist `Z8SpelKern.begin`, ruimt op bij elke `Z9Stop`, precies een keer). `kern/Z9Effect` = tijdelijk effect (klein, kikker, zwaan, pak). `kern/Z9Rit` = onzichtbaar stoeltje langs een lijn of stil. `kern/Z9Ding` = entity `vr_z9_spelding` (stoel, bed, kussen, bal, sleutel, schaakstuk, vakmerk), getekend door `client/Z9Vorm` (dozen, geen modelbestand). `kern/Z9Vraag` = praatscherm met keuzes. `kern/Z9Dag` = dag, drie keer mis, records, melds, "mag dit al". `Z9SpelData` = dagrecord en geefmand (SavedData `vr_z9spelen`).
- Plekken: `Z9Plek.van(id)`: eerst `Z9WereldPlekken.plek` (als GEBOUWD), anders `Z9Ankers` (gemaakt uit de geb-scripts met `spelplek9.py java`).
- Elk deel apart uit te zetten: `Z9Spelen.AAN`. Actie `z9_spel:<naam>`; deel B meldt zich met `Z9Spelen.voeg`.
- Commando: `/guhs vadsrijk z9spelen start|open|dag|pak|schaak|naar|stop|wis` (`open` = geen quest nodig).

## Voor wereld9
`import spelplek9; spelplek9.plaats(W, ankers)` NA alle sprookjes: zet 34 blokken `guhs:vr_z9_spel_*` (zonder botsing) naast de ankers; geeft een fout als er een geen plek heeft. Daarna de ankers uit `NODIG` in Z9WereldPlekken houden (zelfde ids, `anker_...` mag ook zonder `anker_`). `z9_03_hooi_top` = midden boven op de hooiberg (hooiberg-anker -7, +6, -1) is extra.

## Afspraken met anderen
- verhaal9: meld `z9:heg` en de tekst blijven van verhaal; spelen geeft alleen de doorgang (veer). De deurrijen heten `z9_doornheg_*`, zodat verhaals eigen doorgang (sluipen) ook blijft werken.
- `gespeeld` per sprookje telt voor elk ding van dat sprookje: katapult en wijzer -> `bal`, geefmand -> `appelschieten`, broeden -> `koor`, spiegelvraag -> `bedjes`.
- spullen9: leenkleren en zwanenvleugels via actie `z9_leen` (als die er is), anders een bestaande look.
- figuren9: springbedden, skippybal en schaakstukken tekent spelen zelf; losse decorballen blijven van figuren.

## Deel B (pakket `potje`, op zone8/spelen/kern, niets gekopieerd of gewijzigd)
- `Z9Potje` (op `Potje`, gestart met `Z8SpelKern.nieuw`, niet geregistreerd: de toernooilijst kent ze niet). Eindigt met een eigen uitslag en daarna `Z8SpelKern.stop(p, KLAAR)`, dus geen lintjes, beker of Uilke.
- `Ritme9` (op `RitmeSpel`): koor (`z9:koor`, Alle eendjes), dansvloer, spinnewiel (`z9:spin`), vuurdans. Regel: sta op de tegel die oplicht als de tel valt; een verkeerde tegel kost niets.
- `Appels` (op `LeenItem`, `SpelProp`, `Schoten`): zes pijlen, eerst Tukjes appel (`z9:appelschot`).
- `Borden`: niesbaan, linksom, bedjes, klim op `Z8SpelData` / `SpelBord.open` onder eigen ids `z9_*`.
- Blokken erbij: `vr_z9_spel_muziek` (4x), `_boogrek`, `_bord` (4x, model van zone 8); item `vr_z9_leenboog`. Spelnamen staan onder `vadsrijk.z8spelen.spel.z9_*` (de kern leest daar).
