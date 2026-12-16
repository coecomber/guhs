# Wereld-import: volledig

Bron: `C:\Users\Juiced\Documents\GuhScape boss models\Guhscape map\06_wereld_v4\volledig`

## Wat er is
- manifest: X_START 0, Z_START -400, stukmaat [50, 44, 50], y_basis {0: 57, -1: 13, 1: 101}, wereldversie 1
- 1456 stukken in 728 cellen (lagen [-1, 0]), 127.1 MB als .nbt (k -1: 82.3 MB, k 0: 44.8 MB)
- plekken.csv: 8634 plekken {'boom': 8231, 'respawn': 2, 'npc': 53, 'monster': 122, 'bank': 8, 'station': 19, 'winkel': 7, 'kraam': 13, 'visplek': 15, 'altaar': 14, 'moestuin': 21, 'boot': 11, 'uitgang': 7, 'baas': 11, 'parcours': 38, 'rots': 34, 'klimmen': 8, 'ingang': 8, 'kist': 4, 'jaagplek': 8}
- regel 797 (ingang,tolpoort @ 262,63,804): poort met tol (10 guhlden; gratis na de prinsen-quest)
- bomen (csv-id, stamsoort): {('boom', 'boom'): 4340, ('eik', 'eik'): 3747, ('wilg', 'wilg'): 144}; de stamsoort beslist (eiken stam = boom, donkere eik = eik lv 15, jungle = wilg lv 30)
- gebieden.csv: 111 gebieden (9 zonder ouder)
- gekopieerd naar src/main/resources/data/guhs/structure/guhscape/wereld

## Fouten (0)
- geen

## Let op (62)
- regel 546 (npc,jager_stilpoot @ 196,63,460): npc-id onbekend in de code (wordt niet neergezet)
- regel 785 (npc,karavaanhandelaar_dadel @ 188,63,817): npc-id onbekend in de code (wordt niet neergezet)
- regel 787 (npc,kameelhoeder_bult @ 189,63,848): npc-id onbekend in de code (wordt niet neergezet)
- regel 822 (ingang,tombe @ 162,63,974): doel 'raid (later); eindbaas ritme_mika' bestaat niet: de weg blijft dicht
- regel 343 (npc,oude_trilvoet @ 214,63,308): npc-id onbekend in de code (wordt niet neergezet)
- regel 783 (npc,mevrouw_vingervlug @ 220,63,802): npc-id onbekend in de code (wordt niet neergezet)
- regel 784 (npc,waterdrager_klokklok @ 228,63,830): npc-id onbekend in de code (wordt niet neergezet)
- regel 786 (npc,cactusboer_prik @ 243,63,858): npc-id onbekend in de code (wordt niet neergezet)
- regel 788 (npc,schaduwverkoper_parasol @ 222,63,852): npc-id onbekend in de code (wordt niet neergezet)
- regel 335 (monster,minotaurus @ 270,33,230): y is geen grond (minecraft:spruce_trapdoor)
- regel 297 (rots,ijzer @ 291,63,294): op y+1 staat al minecraft:stone (de code zet het object daar)
- regel 299 (npc,mijnbaas_grindbaard @ 297,63,306): npc-id onbekend in de code (wordt niet neergezet)
- regel 548 (npc,pijlenmaker_pluk @ 262,63,450): npc-id onbekend in de code (wordt niet neergezet)
- regel 798 (npc,tolwachter @ 265,63,806): npc-id onbekend in de code (wordt niet neergezet)
- regel 799 (rots,zandsteen @ 289,57,894): onbekende rots
- regel 805 (rots,graniet @ 291,57,898): onbekende rots
- regel 800 (rots,zandsteen @ 293,57,902): onbekende rots
- regel 801 (rots,zandsteen @ 297,57,908): onbekende rots
- regel 298 (rots,kolen @ 303,63,294): op y+1 staat al minecraft:stone (de code zet het object daar)
- regel 305 (npc,smid_vonkje @ 319,63,325): npc-id onbekend in de code (wordt niet neergezet)
- regel 306 (npc,meester_krasnagel @ 331,63,332): npc-id onbekend in de code (wordt niet neergezet)
- regel 309 (monster,dwerg @ 300,63,300): de voeten (y+1) zitten in minecraft:andesite
- regel 229 (npc,bankier_stapeltje @ 329,63,476): npc-id onbekend in de code (wordt niet neergezet)
- regel 802 (rots,zandsteen @ 303,57,893): onbekende rots
- regel 804 (rots,zandsteen @ 310,57,897): onbekende rots
- regel 808 (rots,graniet @ 300,57,889): onbekende rots
- regel 809 (npc,steenhouwer_zandloper @ 302,63,880): npc-id onbekend in de code (wordt niet neergezet)
- regel 803 (rots,zandsteen @ 306,57,904): onbekende rots
- regel 806 (rots,graniet @ 301,57,911): onbekende rots
- regel 807 (rots,graniet @ 309,57,908): onbekende rots
- regel 250 (npc,wapensmid_deukje @ 353,63,529): npc-id onbekend in de code (wordt niet neergezet)
- regel 252 (station,kruidentafel @ 390,63,541): station zonder code
- regel 420 (npc,kruidenvrouw_bosbes @ 400,63,166): npc-id onbekend in de code (wordt niet neergezet)
- regel 547 (npc,boswachter_mos @ 445,63,282): npc-id onbekend in de code (wordt niet neergezet)
- regel 212 (npc,hofklokker_tiktak @ 432,63,477): npc-id onbekend in de code (wordt niet neergezet)
- regel 213 (npc,kraamvrouw_sjoemel @ 426,63,482): npc-id onbekend in de code (wordt niet neergezet)
- regel 256 (npc,stadswacht_stijfnek @ 424,63,556): npc-id onbekend in de code (wordt niet neergezet)
- regel 504 (monster,mika_schurk/stroper @ 480,63,330): de voeten (y+1) zitten in minecraft:campfire
- regel 231 (npc,bankier_stapeltje_2 @ 491,63,465): npc-id onbekend in de code (wordt niet neergezet)
- regel 238 (npc,waard_schuimkop @ 466,63,498): npc-id onbekend in de code (wordt niet neergezet)
- regel 241 (npc,dakloper_wipwap @ 458,63,499): npc-id onbekend in de code (wordt niet neergezet)
- regel 234 (npc,mevrouw_zwiep @ 467,63,538): npc-id onbekend in de code (wordt niet neergezet)
- regel 239 (ingang,riool_tikkerdam @ 470,63,512): y is geen grond (minecraft:iron_trapdoor)
- regel 240 (npc,opzichter_putdeksel @ 472,63,514): npc-id onbekend in de code (wordt niet neergezet)
- regel 549 (npc,klauter_kaatje @ 500,63,264): npc-id onbekend in de code (wordt niet neergezet)
- regel 290 (baas,demon/prutsel @ 560,63,612): de voeten (y+1) zitten in minecraft:amethyst_cluster
- regel 126 (rots,klei @ 607,61,665): op y+1 staat al minecraft:gravel (de code zet het object daar)
- regel 112 (boot,veerpont_knabbelkade @ 684,63,529): y is geen grond (minecraft:air)
- regel 113 (uitgang,guhschool_aankomst @ 684,63,530): y is geen grond (minecraft:air)
- regel 104 (station,spinnewiel @ 658,63,558): station zonder code
- regel 99 (npc,klerk_kwartje @ 727,64,536): npc-id onbekend in de code (wordt niet neergezet)
- regel 573 (npc,juwelier_parelmoer @ 794,63,388): npc-id onbekend in de code (wordt niet neergezet)
- regel 571 (npc,strandjutter_vondst @ 794,63,418): npc-id onbekend in de code (wordt niet neergezet)
- regel 832 (monster,draak @ 822,57,-320): de voeten (y+1) zitten in minecraft:bone_block
- regel 565 (npc,bankier_droogje @ 827,63,383): npc-id onbekend in de code (wordt niet neergezet)
- regel 567 (npc,visbakker_kibbel @ 840,63,402): npc-id onbekend in de code (wordt niet neergezet)
- regel 574 (npc,havenmeester_ankertje @ 842,63,426): npc-id onbekend in de code (wordt niet neergezet)
- regel 588 (npc,vuurtorenwachter_knipoog @ 861,70,148): npc-id onbekend in de code (wordt niet neergezet)
- regel 592 (npc,runenzieneres_golfje @ 856,63,262): npc-id onbekend in de code (wordt niet neergezet)
- regel 575 (npc,visser_zoutsnor @ 862,63,391): npc-id onbekend in de code (wordt niet neergezet)
- regel 660 (station,vuurplek @ 921,63,847): station zonder code
- regel 610 (baas,zeevads @ 978,62,262): y is geen grond (minecraft:water)
