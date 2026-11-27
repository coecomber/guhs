"""Palet voor zone 7 "Vadswatt": koper (ook verweerd groen), messing, donker hout en baksteen, roze vadskracht-gloed.

Nieuwe Vadswatt-blokken bestaan nog niet; alles is benaderd met vanilla 26.1 (koper-familie, goud, donker eiken,
baksteen, roze glas) en een paar bestaande Guhs-blokken. Eén plek om blokken te wisselen.

STIL = True schakelt de hele stad naar "in stilte": gloed uit, ramen donker, koper dof, geen stoom.
"""
M = "minecraft:"
G = "guhs:"
import os as _os
STIL = _os.environ.get("GUHS_Z7_STIL") == "1"   # [zone 7 kaart] the silent city (tiles to a separate folder, see maak7)

_V = {
    # koper (vier verweringsstanden) en messing
    "koper": M + "waxed_copper_block", "koper1": M + "waxed_exposed_copper", "koper2": M + "waxed_weathered_copper",
    "koper3": M + "waxed_oxidized_copper",
    "kkoper": M + "waxed_cut_copper", "kkoper1": M + "waxed_exposed_cut_copper", "kkoper2": M + "waxed_weathered_cut_copper",
    "kkoper3": M + "waxed_oxidized_cut_copper",
    "beitel": M + "waxed_chiseled_copper", "beitel3": M + "waxed_oxidized_chiseled_copper",
    "rooster": M + "waxed_copper_grate", "rooster2": M + "waxed_weathered_copper_grate",
    "rooster3": M + "waxed_oxidized_copper_grate",
    "messing": G + "gouden_kroonlijst"   # [zone 7 kaart] was the concept hv_goudlijst (not in the mod)
    , "messing2": M + "gold_block", "messing_ruw": M + "raw_gold_block",
    # steen en hout
    "baksteen": M + "bricks", "baksteen_donker": M + "deepslate_bricks", "baksteen_bruin": M + "mud_bricks",
    "baksteen_mokka": G + "pastelbaksteen_mokka", "baksteen_roze": G + "pastelbaksteen_roze",
    "steen": M + "stone_bricks", "steen2": M + "polished_andesite", "kassei": M + "cobblestone",
    "tuf": M + "tuff_bricks", "glad": M + "smooth_stone",
    "hout": M + "dark_oak_planks", "balk": M + "stripped_dark_oak_log", "stam": M + "dark_oak_log",
    "hout_licht": M + "spruce_planks",
    # roze accenten
    "roze": M + "pink_concrete", "roze_wol": M + "pink_wool", "magenta": M + "magenta_concrete",
    # grauw (Wijsneus)
    "grauw": M + "light_gray_concrete", "grauw2": M + "gray_concrete", "grauw3": M + "andesite",
    "grauw_steen": M + "polished_andesite", "zwart": M + "black_concrete", "papier": M + "white_concrete",
    # land
    "gras": M + "grass_block[snowy=false]", "aarde": M + "dirt", "akker": M + "farmland[moisture=7]",
    "zand": G + "roze_zand", "zand2": M + "sandstone", "water": M + "water",
    # glas, gloed en licht (wakker)
    "glas": M + "pink_stained_glass", "glas_helder": M + "glass", "glas_licht": M + "light_blue_stained_glass", "kasglas": G + "kasglas",
    "raamlicht": M + "pink_concrete_powder", "gloed": M + "pink_concrete_powder",
    "lamp": M + "waxed_copper_bulb[lit=true,powered=false]", "lantaarn": M + "copper_lantern[hanging=false]",
    "lantaarn_h": M + "copper_lantern[hanging=true]", "lampion": G + "lampion_roze",
    "vuur": M + "magma_block",
}
# in stilte: zelfde vormen, maar dof en donker
_S = dict(_V)
_S.update({
    "glas": M + "gray_stained_glass", "raamlicht": M + "black_concrete", "gloed": M + "waxed_oxidized_copper_grate",
    "lamp": M + "waxed_oxidized_copper_bulb[lit=false,powered=false]",
    "lantaarn": M + "oxidized_copper_lantern[hanging=false]", "lantaarn_h": M + "oxidized_copper_lantern[hanging=true]",
    "lampion": G + "lampion_uit", "vuur": M + "blackstone",
    "koper": M + "waxed_weathered_copper", "koper1": M + "waxed_weathered_copper",
    "kkoper": M + "waxed_weathered_cut_copper", "kkoper1": M + "waxed_weathered_cut_copper",
    "messing": M + "raw_gold_block", "messing2": M + "raw_gold_block",
})

# [zone 7 kaart] the real Vadswatt deco blocks of branch 111-vw-deco (merged; guhs_vw_tools/DECO_IDS.md) instead of the vanilla
# stand-ins (GUHS_Z7_DECO=0 = the old stand-ins). Their `aan` property is the lit/silent switch (STIL writes aan=false).
DECO = _os.environ.get("GUHS_Z7_DECO", "1") != "0"
_V["uikoepel"] = _S["uikoepel"] = M + "waxed_oxidized_cut_copper"
_V["watertank"] = _S["watertank"] = M + "waxed_weathered_copper"
_V["ventkap"] = _S["ventkap"] = M + "waxed_copper_grate"
_V["schoorsteenpot"] = _S["schoorsteenpot"] = M + "decorated_pot[cracked=false,facing=north,waterlogged=false]"
if DECO:
    for _d, _aan in ((_V, "true"), (_S, "false")):
        _d["messing"] = G + "vw_messing"
        _d["gloed"] = G + f"vw_vadsgloed[aan={_aan}]"
        _d["raamlicht"] = G + f"vw_raamlicht[aan={_aan}]"
        _d["uikoepel"] = G + "vw_uikoepel"
        _d["watertank"] = G + "vw_watertank"
        _d["ventkap"] = G + "vw_ventkap"
        _d["schoorsteenpot"] = G + f"vw_schoorsteenpot[aan={_aan}]"

TRAP = {"kkoper": "waxed_cut_copper_stairs", "kkoper1": "waxed_exposed_cut_copper_stairs",
        "kkoper2": "waxed_weathered_cut_copper_stairs", "kkoper3": "waxed_oxidized_cut_copper_stairs",
        "baksteen": "brick_stairs", "steen": "stone_brick_stairs", "hout": "dark_oak_stairs",
        "grauw_steen": "polished_andesite_stairs", "baksteen_donker": "deepslate_brick_stairs"}
PLAAT = {"kkoper": "waxed_cut_copper_slab", "kkoper1": "waxed_exposed_cut_copper_slab",
         "kkoper2": "waxed_weathered_cut_copper_slab", "kkoper3": "waxed_oxidized_cut_copper_slab",
         "baksteen": "brick_slab", "steen": "stone_brick_slab", "hout": "dark_oak_slab", "glad": "smooth_stone_slab",
         "grauw_steen": "polished_andesite_slab"}
STIL_KOPER = {"kkoper": "kkoper2", "kkoper1": "kkoper2"}

# vanilla-blokken die gloeien (alleen in de wakkere stand gebruikt)
GLOEI = {M + "pink_stained_glass", M + "pink_concrete_powder", M + "pearlescent_froglight", M + "waxed_copper_bulb", M + "copper_lantern",
         M + "magma_block", G + "lampion_roze", M + "copper_torch", M + "end_rod"}


def aan():
    """[zone 7 kaart] the lit/silent state of the deco blocks."""
    return "false" if STIL else "true"


def richting(dx, dz):
    """Axis direction (dx, dz) -> facing name (dominant axis)."""
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


def lijn4(p0, p1):
    """[zone 7 kaart] the cells of a 4-connected (x, y or z steps, no diagonals) line from p0 to p1 (for tubes)."""
    import math as _m
    a = [int(_m.floor(v)) for v in p0]
    c = [int(_m.floor(v)) for v in p1]
    uit = [tuple(a)]
    cur = list(a)
    n = max(abs(c[0] - a[0]), abs(c[1] - a[1]), abs(c[2] - a[2]), 1)
    for i in range(1, n + 1):
        doel = [round(a[k] + (c[k] - a[k]) * i / n) for k in range(3)]
        for k in range(3):
            while cur[k] != doel[k]:
                cur[k] += 1 if doel[k] > cur[k] else -1
                uit.append(tuple(cur))
    return uit


def b(k):
    if not isinstance(k, str):
        return k
    d = _S if STIL else _V
    return d.get(k, k)


def trap(k, facing, half="bottom", shape="straight"):
    if DECO and k == "messing":
        return f"{G}vw_messing_trap[facing={facing},half={half},shape={shape},waterlogged=false]"
    if STIL:
        k = STIL_KOPER.get(k, k)
    n = TRAP.get(k)
    s = M + n if n else b(k)
    return f"{s}[facing={facing},half={half},shape={shape},waterlogged=false]"


def plaat(k, typ="bottom"):
    if DECO and k == "messing":
        return f"{G}vw_messing_plaat[type={typ},waterlogged=false]"
    if STIL:
        k = STIL_KOPER.get(k, k)
    n = PLAAT.get(k)
    s = M + n if n else b(k)
    return f"{s}[type={typ},waterlogged=false]"


def staaf(as_="y", koper=True):
    """dunne buis: bliksemafleider (koper) langs een as."""
    f = {"y": "up", "x": "east", "z": "south"}[as_]
    return f"{M}{'waxed_lightning_rod' if koper else 'end_rod'}[facing={f},powered=false,waterlogged=false]"


def ketting(as_="y", soort="iron_chain"):
    return f"{M}{soort}[axis={as_},waterlogged=false]"
