# Zone 8: draaivolgorde van de conceptmodellen

- De conceptrenderer draait X*Y*Z, GeckoLib draait Z*Y*X. Bewezen met GeckoLibs eigen lader en matrices (Proef.java in guhs_vw_tools/z8_zyx_beelden: X*Y*Z 1,64 blok ernaast, Z*Y*X 0). Een draai om EEN as is in beide gelijk.
- `tools/vadsrijk/geckodraai.py` rekent om: `geo()` precies een keer, in het gereedschap dat het concept leest, vlak voor het schrijven; `anims()` voor keyframes van bones met een ruststand om meer assen (GeckoLib telt hoeken op). Alleen waar het meer dan 10 graden scheelt; hele omwentelingen blijven staan.
- Aangepast: vadsrijk_z8wezens (pak), bazenmodellen (schrijf), verhaalfiguren8, raid/modellen (schrijf; de map modellen/ staat nu in GeckoLib-volgorde), z8rijdieren/maak_bron (idem), kerker en raid (animaties). `z8spelen_bron/draak.geo.json` heeft geen generator: een keer omgezet, `geckodraai.json` onthoudt dat (opnieuw draaien doet niets).
- Niet omgezet (met de hand voor GeckoLib of zonder draai om meer assen): vr_z8_spel_mika (van mika.geo), de eigen doosjes van vadsrijk_z8spelen, vr_z8_baas_schaap/oliekan/smeerpunt, vr_eco_zeepkist, alle modellen van zone 1-7.
- Alle generators gaven voor en na de wijziging byte-gelijke bestanden behalve deze draaien; geen enkele textuur veranderd.
