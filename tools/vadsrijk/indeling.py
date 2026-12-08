"""T-WERELD: THE world layout of Het Vadsrijk (wereldindeling W-3) for the map generators.

Mirror of src/main/java/nl/juiced/guhs/feature/vadsrijk/indeling/VadsrijkZones.java (change BOTH, then regenerate the map).
Every zone keeps building in its own LOCAL coordinates;   world = local + (dx, dz)   (y never shifts). Offsets are multiples of
64, so a local tile (tx, tz) becomes world tile (tx + dx/64, tz + dz/64).
"""

TEGEL = 64

# zone -> (dx, dz); local = world for zone 1, 4, 5, 6
KAMP_DX, KAMP_DZ = -384, 0          # Knuffelkamp: local = the old camp coordinates (island around (0, 1000))
Z2_DX, Z2_DZ = 704, 1344            # zone 2: local = the old zone-2 frame (Kandijkom (0, -2400), zone2/plan.py)
Z3_DX, Z3_DZ = 1404, -576           # zone 3: local = relative to the trunk axis (zone3/plan3.py TX_STAM/TZ_STAM)

# tile boxes (inclusive tile indices, WORLD) per zone (WERELDINDELING §2)
TEGELS = {
    "kamp": (-8, 13, -4, 18),
    "z1": (-11, -11, 11, 9),
    "z2": (6, -23, 15, -13),
    "z3": (16, -16, 26, -3),
    "z4": (27, -12, 39, -5),
    "z5": (38, -12, 49, -5),
    "z6": (51, -18, 66, -7),        # U-Z6WERELD: Het Zijdeland (the zone box x 3280..4180, z -1060..-460 + a coast margin)
    "z7": (55, -39, 69, -26),       # zone 7 Vadswatt (zone7/plan7.py: local = relative to the Centrale (3840, -1920))
    "z8": (71, -13, 90, 1),         # zone 8 Het Ridderrijk (zone8/plan8.py: local = world; tz <= -14 is the Paradise ring, hands off)
    "z9": (87, -26, 98, -14),       # zone 9 Het Opengeslagen Boek (zone9/plan9.py: local = world)
    "z10": (73, -58, 90, -34),      # zone 10 De Holle Berg (zone10, land slice: local = world)
    # z10-land VERZOEK: Het Keizerrijk's tiles (zone10/maak10.py writes them with the mountain), so the mainland generator never
    # overwrites them: east of the zone-10 box, and the strip north of it (De Grauwe Kammen up to the north coast)
    "z11": (91, -65, 108, -33),
    "z11_noord": (70, -65, 90, -59),
}
# land (content) boxes, WORLD: minx, minz, maxx, maxz
LAND = {
    "kamp": (-488, 886, -258, 1106),
    "z1": (-640, -650, 640, 650),
    "z2": (434, -1436, 974, -806),
    "z3": (1166, -897, 1725, -338),
    "z4": (1740, -716, 2540, -266),
    "z5": (2440, -660, 3150, -380),
    "z6": (3280, -1060, 4180, -460),   # U-Z6WERELD
    "z7": (3520, -2478, 4479, -1601),  # zone 7 Vadswatt (relocated 448 north, continent layout)
    "z8": (4544, -832, 5823, 127),     # zone 8 Het Ridderrijk
    "z9": (5568, -1664, 6335, -833),   # zone 9 Het Opengeslagen Boek
    "z10": (4672, -3712, 5823, -2113),   # zone 10 De Holle Berg
    "z11": (5440, -4032, 6847, -2497),   # zone 11 Het Keizerrijk (tx 85..106 x tz -63..-40; overlaps zone 10: only VastelandVorm.inKeizer there)
}

# airship harbours of the transitions (W-3 §4): id -> (name, x, y-stand, z, zone). POI ids: haven_<van>_<naar>_vertrek
HAVENS = {
    "haven_z1_z2_vertrek": ("Noordklifhaven", 150, 121, -600, "z1"),
    "haven_z2_z1_vertrek": ("Kandijkom-dok", 704, 91, -900, "z2"),
    "haven_z2_z3_vertrek": ("Galmdok", 955, 111, -835, "z2"),
    "haven_z3_z2_vertrek": ("Weststeiger", 1190, 171, -590, "z3"),
    "haven_z3_z4_vertrek": ("Oosttaksteiger", 1630, 171, -500, "z3"),
    "haven_z4_z3_vertrek": ("Lampionhaven (luchthaven)", 1800, 71, -470, "z4"),
}
# viewpoints at the transitions (W-3 §5.2)
UITKIJK = {
    "u1_noordkliftop": ("Noordkliftop", 300, 151, -560, "z1"),
    "u2_kandijkom_balkon": ("Kandijkom-balkon", 690, 101, -880, "z2"),
    "u3_galmkam": ("Galmkam", 940, 151, -980, "z2"),
    "u4_westtak": ("Westtak-uitkijk", 1200, 176, -640, "z3"),
    "u6_oosttak": ("Oosttak-uitkijk", 1645, 181, -470, "z3"),
}


def van_andere_zone(tx, tz, eigen):
    """Is world tile (tx, tz) inside the tile box of another zone than `eigen` (never delete or write those)?"""
    for k, (a0, b0, a1, b1) in TEGELS.items():
        if k != eigen and k != "kamp" and a0 <= tx <= a1 and b0 <= tz <= b1:
            return True
    return False


def kamp(x, z):
    return x + KAMP_DX, z + KAMP_DZ


def z2(x, z):
    return x + Z2_DX, z + Z2_DZ


def z2_lokaal(x, z):
    return x - Z2_DX, z - Z2_DZ


def schuif(o, dx, dz, overslaan=("level",)):
    """Shift every [x, y, z] number triple in a nested POI tree by (dx, dz) (keys in `overslaan` are not positions)."""
    if isinstance(o, list) and len(o) == 3 and all(isinstance(v, (int, float)) for v in o):
        return [type(o[0])(o[0] + dx), o[1], type(o[2])(o[2] + dz)]
    if isinstance(o, dict):
        return {k: (v if k in overslaan else schuif(v, dx, dz, overslaan)) for k, v in o.items()}
    if isinstance(o, list):
        return [schuif(v, dx, dz, overslaan) for v in o]
    return o
