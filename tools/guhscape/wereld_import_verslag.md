# Wereld-import: testgebied

Bron: `C:\Users\Juiced\Documents\GuhScape boss models\Guhscape map\06_wereld_v4\testgebied`

## Wat er is
- manifest: X_START 0, Z_START -400, stukmaat [50, 44, 50], y_basis {0: 57, -1: 13, 1: 101}, wereldversie 1
- 48 stukken in 24 cellen (lagen [-1, 0])
- plekken.csv: 235 plekken {'boom': 194, 'respawn': 1, 'npc': 7, 'monster': 24, 'baas': 3, 'ingang': 2, 'uitgang': 1, 'bank': 1, 'winkel': 1, 'station': 1}
- bomen (csv-id, stamsoort): {('boom', 'boom'): 95, ('eik', 'eik'): 83, ('wilg', 'wilg'): 16}; de stamsoort beslist (eiken stam = boom, donkere eik = eik lv 15, jungle = wilg lv 30)
- gebieden.csv: 15 gebieden (4 zonder ouder)
- gekopieerd naar src\main\resources\data\guhs\structure\guhscape\wereld

## Fouten (0)
- geen

## Let op (1)
- regel 150 (ingang,dichte_pas @ 566,63,29): doel 'grommarken (nog niet gebouwd)' bestaat niet: de weg blijft dicht
