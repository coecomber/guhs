# STAPJES_RAPPORT: half steps on the built walking routes (tools/vadsrijk/stapjes.py)

GENERATED 2026-11-27 16:52 (all steps in the ledger stapjes_log.json; a dry run found nothing new): 921 tiles, 9420 blocks.
(a) = the higher route block became a stair, (b) = a stair/slab put on the lower block in front of it.

| zone | stapjes | (a) | (b) |
|---|---|---|---|
| kamp | 93 | 93 | 0 |
| z1 | 5561 | 5552 | 9 |
| z2 | 1305 | 1282 | 23 |
| z3 | 1282 | 1263 | 19 |
| z4 | 433 | 387 | 46 |
| z5 | 746 | 612 | 134 |

Not fixed: no room for a stair 47, no material 195; natural step line too long (left alone, nature) 160.
2-block rises on a route: 0 made into a 2-step stair; 14 reported (step line longer than 7 = a wall/terrace edge: 0, no material 3, no room 11).

## Biggest spots per zone (look in the dev client: /tp x y z)

### kamp

- -386 75 1119: 12 blocks (e.g. minecraft:stone_brick_stairs)
- -440 87 1022: 10 blocks (e.g. minecraft:stone_brick_stairs)
- -412 88 1063: 9 blocks (e.g. minecraft:spruce_stairs)
- -382 89 1105: 6 blocks (e.g. minecraft:stone_brick_stairs)
- -418 87 975: 5 blocks (e.g. minecraft:spruce_stairs)
- -429 88 922: 5 blocks (e.g. minecraft:stone_brick_stairs)
- -382 87 1077: 5 blocks (e.g. minecraft:spruce_stairs)
- -383 88 1091: 4 blocks (e.g. minecraft:stone_brick_stairs)

### z1

- 304 38 -333: 143 blocks (e.g. minecraft:spruce_stairs)
- 350 56 -256: 142 blocks (e.g. minecraft:spruce_stairs)
- -179 100 -376: 126 blocks (e.g. minecraft:spruce_stairs)
- 321 56 -325: 121 blocks (e.g. minecraft:spruce_stairs)
- 80 80 40: 106 blocks (e.g. minecraft:cherry_stairs)
- 418 47 -247: 97 blocks (e.g. minecraft:spruce_stairs)
- -350 106 -375: 93 blocks (e.g. minecraft:spruce_stairs)
- 207 41 -278: 91 blocks (e.g. minecraft:spruce_stairs)

### z2

- 898 141 -1082: 44 blocks (e.g. minecraft:spruce_stairs)
- 702 95 -1149: 43 blocks (e.g. minecraft:spruce_stairs)
- 880 123 -1076: 42 blocks (e.g. minecraft:spruce_stairs)
- 898 134 -1072: 41 blocks (e.g. minecraft:spruce_stairs)
- 924 129 -869: 40 blocks (e.g. minecraft:spruce_stairs)
- 801 143 -1237: 39 blocks (e.g. minecraft:spruce_stairs)
- 873 111 -911: 38 blocks (e.g. minecraft:spruce_stairs)
- 898 122 -896: 38 blocks (e.g. minecraft:spruce_stairs)

### z3

- 1376 78 -537: 35 blocks (e.g. minecraft:spruce_stairs)
- 1404 140 -603: 27 blocks (e.g. minecraft:spruce_stairs)
- 1612 154 -785: 27 blocks (e.g. minecraft:spruce_stairs)
- 1332 66 -733: 25 blocks (e.g. minecraft:spruce_stairs)
- 1574 67 -593: 24 blocks (e.g. minecraft:spruce_stairs)
- 1347 207 -490: 23 blocks (e.g. minecraft:spruce_stairs)
- 1403 77 -632: 23 blocks (e.g. minecraft:spruce_stairs)
- 1404 61 -596: 23 blocks (e.g. minecraft:dark_oak_stairs)

### z4

- 2387 80 -495: 38 blocks (e.g. guhs:knuffelsteen_trap)
- 1857 76 -490: 34 blocks (e.g. guhs:knuffelsteen_trap)
- 2536 217 -468: 28 blocks (e.g. guhs:viltsteen_tegels_trap)
- 2536 212 -593: 26 blocks (e.g. guhs:viltsteen_tegels_trap)
- 1859 66 -458: 21 blocks (e.g. guhs:knuffelsteen_trap)
- 2536 220 -520: 21 blocks (e.g. guhs:viltsteen_tegels_trap)
- 2130 67 -568: 20 blocks (e.g. guhs:knuffelsteen_trap)
- 2536 211 -442: 19 blocks (e.g. guhs:viltsteen_tegels_trap)

### z5

- 2553 212 -437: 50 blocks (e.g. guhs:viltsteen_tegels_trap)
- 2890 200 -493: 41 blocks (e.g. guhs:viltsteen_tegels_trap)
- 2890 199 -548: 39 blocks (e.g. guhs:viltsteen_tegels_trap)
- 2553 216 -590: 35 blocks (e.g. guhs:viltsteen_tegels_trap)
- 2864 203 -502: 35 blocks (e.g. minecraft:spruce_stairs)
- 2554 219 -462: 32 blocks (e.g. guhs:viltsteen_tegels_trap)
- 2558 210 -608: 28 blocks (e.g. guhs:viltsteen_tegels_trap)
- 2865 201 -547: 22 blocks (e.g. minecraft:spruce_stairs)

## Why no stair could go in (top reasons)

- 44x geen trap voor guhs:wolkenweide_steen
- 1x geen trap voor guhs:tegel_hartjes
- 1x boven B minecraft:pink_tulip
- 1x boven B minecraft:allium

## 2-block rises on a route, not changed (x y z, up-direction, why) (first 14 of 14)

- 666 119 -1164 north plek
- 1670 168 -883 east plek
- 1671 185 -852 south plek
- 2472 73 -566 north plek
- 2473 73 -566 north plek
- 2474 73 -565 east plek
- 2474 73 -564 east plek
- 2471 73 -565 west plek
- 2471 73 -564 west plek
- -362 95 -388 south plek
- 82 65 531 south plek
- -259 86 1024 east materiaal
- -259 86 1026 east materiaal
- -259 86 1027 east materiaal

## No room for a stair (first 47 of 47)

- 2551 215 -596 south
- 2553 219 -581 east
- 2558 212 -606 south
- 2552 213 -602 south
- 2552 215 -596 south
- 2552 219 -580 south
- 2559 211 -608 south
- 2562 212 -606 south
- 2584 219 -581 south
- 2586 219 -581 south
- 2602 218 -581 south
- 2616 209 -612 south
- 2617 209 -612 south
- 2628 210 -609 south
- 2634 217 -581 south
- 2638 217 -581 south
- 2646 217 -581 south
- 2655 209 -611 south
- 2656 209 -611 south
- 2658 209 -611 south
- 2659 209 -611 south
- 2687 209 -607 south
- 2534 218 -567 east
- 2534 218 -566 east
- 2534 220 -545 east
- 2534 220 -544 east
- 2554 224 -521 east
- 2554 224 -520 east
- 2554 224 -519 east
- 2881 201 -547 south
- 2886 201 -546 south
- 2889 201 -546 south
- 2898 202 -542 south
- 2883 201 -547 west
- 2534 219 -480 east
- 2534 214 -452 east
- 2534 219 -481 east
- 2718 219 -496 north
- 2877 200 -489 north
- 2879 200 -489 north
- 2880 200 -489 north
- 2539 210 -436 north
- 2534 213 -448 east
- 2578 211 -429 north
- 2580 211 -429 north
- 2692 209 -433 north
- 345 152 -376 north

## No stair material (first 60 of 195)

- 2534 211 -597 guhs:wolkenweide_steen
- 2534 212 -594 guhs:wolkenweide_steen
- 2534 213 -591 guhs:wolkenweide_steen
- 2535 209 -603 guhs:wolkenweide_steen
- 2535 211 -598 guhs:wolkenweide_steen
- 2535 214 -588 guhs:wolkenweide_steen
- 2535 215 -584 guhs:wolkenweide_steen
- 2536 210 -601 guhs:wolkenweide_steen
- 2537 209 -604 guhs:wolkenweide_steen
- 2538 217 -578 guhs:wolkenweide_steen
- 2540 217 -581 guhs:wolkenweide_steen
- 2543 218 -579 guhs:wolkenweide_steen
- 2545 218 -581 guhs:wolkenweide_steen
- 2551 212 -604 guhs:wolkenweide_steen
- 2551 217 -589 guhs:wolkenweide_steen
- 2552 216 -593 guhs:wolkenweide_steen
- 2557 220 -578 guhs:wolkenweide_steen
- 2535 213 -592 guhs:wolkenweide_steen
- 2536 209 -603 guhs:wolkenweide_steen
- 2536 217 -576 guhs:wolkenweide_steen
- 2537 213 -593 guhs:wolkenweide_steen
- 2537 215 -586 guhs:wolkenweide_steen
- 2539 217 -580 guhs:wolkenweide_steen
- 2541 211 -602 guhs:wolkenweide_steen
- 2544 218 -580 guhs:wolkenweide_steen
- 2553 214 -599 guhs:wolkenweide_steen
- 2553 216 -593 guhs:wolkenweide_steen
- 2553 218 -585 guhs:wolkenweide_steen
- 2554 213 -602 guhs:wolkenweide_steen
- 2554 214 -600 guhs:wolkenweide_steen
- 2559 212 -606 guhs:wolkenweide_steen
- 2560 220 -578 guhs:wolkenweide_steen
- 2565 211 -609 guhs:wolkenweide_steen
- 2566 220 -579 guhs:wolkenweide_steen
- 2576 220 -578 guhs:wolkenweide_steen
- 2585 219 -581 guhs:wolkenweide_steen
- 2588 211 -609 guhs:wolkenweide_steen
- 2591 219 -579 guhs:wolkenweide_steen
- 2592 219 -579 guhs:wolkenweide_steen
- 2593 211 -609 guhs:wolkenweide_steen
- 2602 210 -611 guhs:wolkenweide_steen
- 2603 210 -611 guhs:wolkenweide_steen
- 2607 210 -610 guhs:wolkenweide_steen
- 2608 210 -610 guhs:wolkenweide_steen
- 2609 210 -610 guhs:wolkenweide_steen
- 2610 209 -612 guhs:wolkenweide_steen
- 2613 209 -612 guhs:wolkenweide_steen
- 2629 210 -609 guhs:wolkenweide_steen
- 2637 217 -581 guhs:wolkenweide_steen
- 2639 217 -581 guhs:wolkenweide_steen
- 2646 210 -609 guhs:wolkenweide_steen
- 2647 209 -611 guhs:wolkenweide_steen
- 2657 217 -580 guhs:wolkenweide_steen
- 2660 217 -580 guhs:wolkenweide_steen
- 2663 209 -610 guhs:wolkenweide_steen
- 2663 210 -608 guhs:wolkenweide_steen
- 2668 209 -610 guhs:wolkenweide_steen
- 2669 217 -579 guhs:wolkenweide_steen
- 2670 209 -609 guhs:wolkenweide_steen
- 2684 216 -581 guhs:wolkenweide_steen

