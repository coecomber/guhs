# Zone 9 Het Opengeslagen Boek, slice spullen (120-z9-spullen)

## Wat waar
- **Generator:** `tools/features/vadsrijk_z9spullen.py` (teksten, texturen, modellen, blokstanden, buit, tags). Renderblad: `python tools/vadsrijk/zone9/spullenblad.py <map>` (rekent de json-modellen zelf na; beelden in `guhs_vw_tools/z9_spullen_beelden/`).
- **Hoeden (6):** gewone `Cosmetica`-hoofddingen `accessoire:z9_<id>`, bron `vlag:z9_slot_<sprookje>`; de Slaapmuts is `geheim:z9_doorn` ("???", want Doornguhsje is verborgen) en komt alleen via `Z9Beloningen`. Tekent `KledingLaag` zelf. Lint, slaapmuts en kroon zijn te verven.
- **Kleren (4 + zwanenvleugels):** `Z9Kleren`: drie eigen plekken (voeten, benen, borst), alles tegelijk te dragen, in de accountopslag van de kledingkast (`KledingData`: `z9heeft`, `z9keuze`). Tekent `client/Z9KlerenLaag` (over harnas heen dikker, niet verder dan 48 blokken), overal zichtbaar zoals de andere cosmetica.
- **Lenen:** `z9_leen:<id>:<seconden>` (ook `Z9Kleren.leen`): elk stuk, elke hoed of `zwanenvleugels`; weg bij uitloggen of buiten het Vadsrijk. `z9_leen:weg` = alles terug.
- **Sier (21 blokken):** `vr_z9_sier_*` in `Z9Sier` + `Z9SierBlokken`. Niets aanklikbaar, dus geen blokuitleg.
- **Beloningen:** `Z9Beloningen` hangt aan `Z9Stand.BIJ_SLOT` + een check per tien tellen: kleding, sier en titels komen vanzelf. Sier gaat **per Post naar huis** (in het Vadsrijk kun je niets plaatsen; huis en Knuffelkwartier zijn de thuiskant), een keer per account. Verder `z9_sier:<id>[:n]` (Zakdoek van de wolf), ook een keer per account.
- **Titels (5):** `vr_z9_{verteller,lezer,uitslaper,vierde_bigguh,vrolijke_bende}`; het account onthoudt ze (`z9titels`), dus ook op een ander karakter.

## Besluiten
- Het Elastieken Muiltje is er een (rechtervoet): "Het andere ligt nog op de trap." De Linkerlaarzen zijn twee linkerlaarzen, elk een eigen kleur (anders lopen ze in elkaar over).
- Guhbins Hoed heeft een veer en geen vogel (die zit op de zijne). Slaapmuts met slaapmasker SSST zoals Doornguhsje.
- Gouden Draad: koppelt aan elke draad ernaast en aan het vlak waar je hem op zette (niet aan elke muur). Kaftgordijn: roe op de bovenste, zoom op de onderste. Leeslint: zwaluwstaart aan beide uiteinden. Zakdoek Maat Wolf is 2 x 2 blokken groot op een plek van een.
- De sierrecepten zelf (Boekensteun, Leeslint, Kaftgordijn, Inktpotlamp) en het eten zijn van leven9; `Recepten`: soort `post:`, resultaat `Z9Sier.stapel(id, n)`.

## Verzoek
`guhs_vw_tools/z9_spullen_kledingkast.patch` (na de merge van z8-wapen; past op die versie): tab "Kleren" in `KledingScherm` en een regel in `KledingLaag` (eigen vleugels weg zolang je zwanenvleugels leent). Zonder de patch werkt alles behalve het kiezen in het scherm; dan `/guhs vadsrijk z9spullen draag <id>`.

## Spiekregels
- `/guhs vadsrijk z9spullen alles` (alle kleding in je kast, toets O), `draag <id>`, `leen <id> <sec>`, `sier` (16 van elk blok), `beloon` (nakijken).
- Tests: `-Pgt=Z9Spullen,Z9Contract`.
