"""Zone 9, slice figuren: where the loose models (blocks vr_z9_ding_<id>) stand, from the builders' anchors and movement lines. For wereld9:

    import dingen9_plek
    for (x, y, z, blok) in dingen9_plek.plaatsen(ankers, beweging, get):     # world coordinates
        zet(x, y, z, blok)                                                   # "minecraft:air" = take the block stand-in away

ankers   = {name: (x, y, z, yaw)} (any of the names: z9_05_muis_1 or z9_balzaal_muis_1, with or without "anker_")
beweging = [{"wat": ..., "p": (x, y, z), ...}] of all the scripts
get      = function (x, y, z) -> block name, or None (then no stand-ins are cleared)

NOT placed here (they move or differ per viewer; same model files, other slice): spiegelzwaan and kasteelmuur (decor9), the falling ball, the
chess pieces, sleutel, schepnet (spelen9), eendje (leven9), groot_wiel (blocks stand there), reuzenguh (needs an open
space of 17 x 10 x 18 behind the false window).
"""
import math
import re

BLUBS = ("nat", "natter", "natst", "plons", "spetter", "drup", "handdoek")
PAKKEN = ("keizerlijk", "kwakkend", "zwierig", "eerlijk", "belegen", "geleerd", "kikkerlijk")
LAARS = {"brown": "bruin", "red": "rood", "green": "groen"}


def blok(ding, yaw=0.0, water=False):
    return f"guhs:vr_z9_ding_{ding}[rotation={int(round((yaw % 360) / 22.5)) % 16},waterlogged={'true' if water else 'false'}]"


def van_anker(naam, yaw):
    """(thing, yaw, waterlogged) of an anchor, or None."""
    n = re.sub(r"^(anker_)?z9_", "", naam)
    m = re.fullmatch(r"(?:05|balzaal)_muis_([1-6])", n)
    if m:
        return "muis", yaw, False
    if naam.startswith("anker_") and re.fullmatch(r"(?:05|balzaal)_wijzer", n):
        return "klokwijzers", 0, False
    m = re.fullmatch(r"(?:07|blubs)_bed_([1-7])", n)
    if m:
        return "bedje_" + BLUBS[int(m.group(1)) - 1], 0, True            # the foot board with the name looks over the pond
    m = re.fullmatch(r"(?:08|kikker)_bal_([1-9])", n)
    if m:
        return "gouden_bal", 67.5 * int(m.group(1)), False
    m = re.fullmatch(r"(?:09|lelijk)_bed_([1-5])", n)
    if m:
        return ("eierbed_klein" if m.group(1) == "5" else "eierbed"), yaw, False
    if re.fullmatch(r"(?:10|kast)_dubbel_[1-7]", n):
        return "dubbel", 0, False
    if re.fullmatch(r"(?:05|balzaal)_muiltje", n):
        return "muiltje", 0, False
    if re.fullmatch(r"(?:01|toren)_paard", n):
        return "paard", yaw, False
    return None


def van_beweging(b):
    """[(thing, dx, dy, dz, yaw)] of a movement line."""
    w = b["wat"]
    if w == "vlecht_model":
        return [("vlecht", 0, 2, 0, 180)]                                # (the cell two above the first step: dingen9.VLECHT_CEL)
    if w == "haar_vlechtje":
        return [("haarsliert", 0, 0, 0, 292.5)]
    if w.startswith("pannenkoek hangt"):
        return [("pannenkoek", 0, 0, 0, 30)]
    if w in ("ontbijttoren", "gooikussen", "emmer", "windvaan"):
        return [(w, 0, 0, 0, 0)]
    if w == "lege_hanger":
        return [("hanger", 0, -1, 0, 0)]
    if w == "zwevende theekop":
        return [("theekop", 0, 0, 0, 0)]
    if w == "zwevende stoel":
        return [("stoel", 0, 0, 0, 0)]
    if w.startswith("linkerlaars op sokkel"):
        return [("laars_" + LAARS.get(b.get("kleur"), "bruin"), 0, 0, 0, 0)]
    return []


def plaatsen(ankers, beweging, get=None):
    uit, gehad = [], set()
    for naam, a in sorted(ankers.items()):
        x, y, z = (int(math.floor(v)) for v in a[:3])
        yaw = a[3] if len(a) > 3 else 0
        d = van_anker(naam, yaw)
        if d is None or (d[0], x, y, z) in gehad:
            continue
        gehad.add((d[0], x, y, z))
        if d[0] == "muiltje":                                             # on the barrel beside the fitting bench (a pink stair stands in)
            x, y, z = x - 2, y + 1, z - 2
        if d[0].startswith("eierbed") and get:
            for dx, dz in ((1, 0), (0, 1), (-1, 0), (0, -1)):             # the ring of shell stairs or slabs
                if "pleister_vanille" in (get(x + dx, y, z + dz) or ""):
                    uit.append((x + dx, y, z + dz, "minecraft:air"))
        uit.append((x, y, z, blok(*d)))
        if d[0] == "dubbel":
            k = int(naam[-1])
            uit.append((x, y + 1, z, blok("pak_" + PAKKEN[k - 1], d[1])))
    for b in beweging:
        x, y, z = (int(math.floor(v)) for v in b["p"])
        for ding, dx, dy, dz, yaw in van_beweging(b):
            uit.append((x + dx, y + dy, z + dz, blok(ding, yaw)))
    return uit
