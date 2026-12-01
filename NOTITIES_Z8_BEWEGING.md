# NOTITIES Z8 BEWEGING (zone 8 Het Ridderrijk, slice beweging)

Java `feature/vadsrijk/zone8/beweging/**` + client-tekenaars in `contra/client/Z8*.java`; teksten `tools/features/vadsrijk_z8beweging.py`;
modellen en banen `tools/vadsrijk/zone8/beweging/modellen8.py` (met de hand; leest renders-ridders, burchtz, burchtn, guhs_vw_tools).

## Wat waar
- `Banen` (data/guhs/vadsrijk/z8/banen.json): vliegbaan_1 (kabel), vliegbaan_2 en _3 (glijbanen), lange_baan (kabel, laatste stuk omlaag naar
  `z8_lange_baan_eind`), rondvaart (gesloten, 1220 lang). Ritten: die vier + zwaan_rond + tuin_1..4.
- `Z8Banen`: actie `z8_baan:<rit>`. Altijd op de vloer aan het eind: aankomen, sluipen van een zwaan, uitloggen, zitje weg, crash (extra "rit").
- `BaanZitje`: voertuig, beide kanten rekenen dezelfde plek (zoals TramCabine). `Toestellen` + `Z8Toestel`: klikbare dingen als entity (geen
  blok, niets in de kaart), komen terug als een speler binnen 80 blokken is en zone 8 open is.
- `Z8Puzzels`: hert, zwaan, beer + de boterhammen (katrol; alleen tijdens z8_be1_ketting; ketel tijdens/na z8_be3_ketel).
- `Z8Scenes`: actie `z8_scene:<id>[+<id>...]`. Acht op het praatscherm, drie films. Eindigt precies een keer, dan de melding. Film kan niet
  (andere dimensie, al bezig, afgebroken): als tekst. Uitloggen halverwege: na het inloggen als tekst, dan pas de melding.
- `Z8Films`: de scripts (engine `feature/verhaal/Cutscene`, ondertitels lopen vanzelf; overslaan = knop ingedrukt houden, bij een film die je al zag).
  De finale heet alleen in taal bij zijn naam (sleutels scene.guhs.vr_z8_*, vadsrijk.z8verhaal.scene.*).
- Client: `Z8Decor` hangt aan een client-entity bij de camera en tekent zwanen, kabels, masten en het filmdecor (`Z8FilmDecor`);
  `FilmSpeler` = acteurs. Ridderpaard `guhs:vr_eco_ridderpaard`, `guhs:vr_z8raid_baas_brie` en `_streng`, npc-uiterlijk `z8_brie`, `z8_streng`,
  `z8_bram`, `z8_grasmat`, `z8_stijf` worden gebruikt zodra ze bestaan; tot dan een stand-in.

## Zelf kijken (zone 8 open, opnieuw inloggen)
/guhs vadsrijk z8beweging baan vliegbaan_1|vliegbaan_2|vliegbaan_3|lange_baan|zwaan_rond|tuin_1..4
/guhs vadsrijk z8beweging plek vliegbaan_1|steiger|katrol_1|puzzel_hert|puzzel_zwaan ...   (tp naar het toestel)
/guhs vadsrijk z8beweging puzzel hert|zwaan|beer [los]
/guhs vadsrijk z8beweging scene poort|vier_tenten|burcht_schuift|finale|tafel|broodmes|mol_boven|medaille|brief|knabbel|troonzaal8
/guhs vadsrijk z8beweging reset

## Let op
- Films gaan vanuit hun eigen plek: burcht_schuift om het midden van de Dassenburcht (5650,76,-270), finale om het midden van de steekspelbaan (5114,64,-351) (kasteel op +282, +6, -11), troonzaal hoog boven de speler.
- De echte Dassenburcht staat tijdens burcht_schuift achter het model (camera laag op de as, model 1-8 blokken ervoor, 0,6 % groter).
- Masten van de Lange Baan worden door de client getekend (geen blokken, je loopt erdoorheen), 4 blokken links van de kabel.
- Vlaggen op de torens staan al als wol in de tegels; de lijst "vlag" wordt niet bewogen.
- Wijzigingen buiten eigen mappen: Mesh.Bouwer (kanten, vulling), Tekenaar.matrix(), SceneLaden.film/filmKlaar, CutsceneSpeler.anker()
  (gemarkeerd `z8-beweging VERZOEK`).
