"""Knabbelstede generator: build helpers (copy of guhscape/renders/_bron/bouw_ks.py, the approved concept).

Changes against the render copy (search for "GEN:"):
- the trees (boom/wilg/den) are not built here: they become real Guhscape trees (GsBoom, placed by the mod), so they are
  only recorded in S.bomen as (soort, x, y, z);
- the guh ears (oortjes) stay data (S.oren) and become the block guhs:dakoortje in maak_knabbelstede.py;
- doors of the vakwerk houses stand on the floor (the render put them one block too high).
Works on ks_vol.Scene (x east, y up, z south).
"""
import math, random
import ks_vol as V

M = "minecraft:"
st = V.stairs
sl = V.slab
R = random.Random(7)

# ---------------- palet (een plek om te wisselen) ----------------
P = {
    "gras": M + "grass_block[snowy=false]", "aarde": M + "dirt", "steen": M + "stone",
    "pad": M + "dirt_path", "grind": M + "gravel", "grof": M + "coarse_dirt", "zand": M + "sand", "modder": M + "mud",
    "kassei": M + "cobblestone", "plein": M + "stone_bricks", "plein2": M + "polished_andesite",
    "plein3": M + "andesite", "mosplein": M + "mossy_cobblestone",
    # muren
    "vakwerk": M + "stripped_spruce_log", "leem": M + "white_terracotta", "leem2": M + "smooth_sandstone",
    "plank": M + "spruce_planks", "plank_d": M + "dark_oak_planks", "balk_d": M + "dark_oak_log",
    "sokkel": M + "cobblestone", "sokkel2": M + "mossy_cobblestone",
    "burcht": M + "stone_bricks", "burcht_mos": M + "mossy_stone_bricks", "burcht_barst": M + "cracked_stone_bricks",
    "burcht_rand": M + "polished_andesite", "kerksteen": M + "tuff_bricks", "kerksteen2": M + "polished_tuff",
    # daken
    "dak_bruin": M + "spruce", "dak_donker": M + "dark_oak", "dak_lei": M + "deepslate_tile", "dak_mud": M + "mud_brick",
    # guh-accenten
    "oor": M + "pink_terracotta", "oor_buiten": M + "brown_terracotta", "gezicht_hout": "guhs:vadshout_gezicht",
    "gezicht_steen": "guhs:knuffelsteen_gezicht", "vaandel_b": "guhs:hoogvads_vaandel_boven",
    "vaandel_o": "guhs:hoogvads_vaandel_onder", "guhraam": "guhs:glasinlood_guh_ruit", "luik": "guhs:guh_luik_roze",
    "roze_bloem": M + "pink_petals[facing=north,flower_amount=4]", "glas": M + "glass_pane",
}

DAK_STAIRS = {"dak_bruin": M + "spruce_stairs", "dak_donker": M + "dark_oak_stairs",
              "dak_lei": M + "deepslate_tile_stairs", "dak_mud": M + "mud_brick_stairs",
              "dak_roze": "guhs:guh_dakpan_roze_trap", "dak_grijs": "guhs:guh_dakpan_grijs_trap"}
DAK_SLAB = {"dak_bruin": M + "spruce_slab", "dak_donker": M + "dark_oak_slab", "dak_lei": M + "deepslate_tile_slab",
            "dak_mud": M + "mud_brick_slab", "dak_roze": "guhs:guh_dakpan_roze_plaat",
            "dak_grijs": "guhs:guh_dakpan_grijs_plaat"}
DAK_BLOK = {"dak_bruin": M + "spruce_planks", "dak_donker": M + "dark_oak_planks", "dak_lei": M + "deepslate_tiles",
            "dak_mud": M + "mud_bricks", "dak_roze": "guhs:guh_dakpan_roze", "dak_grijs": "guhs:guh_dakpan_grijs"}


def pick(*opts):
    return R.choice(opts)


# ---------------- basis ----------------
def doos(S, x1, y1, z1, x2, y2, z2, s, roof=False):
    S.fill(x1, y1, z1, x2, y2, z2, s, roof=roof)


def stair_s(dak, facing, half="bottom", shape="straight"):
    return st(DAK_STAIRS[dak], facing, half, shape)


def oortjes(S, x, y, z, facing, afstand=2, langs="x", sc=1.0):
    """Twee guh-oortjes (extra-quads, zie figuren_ks.dakoor) rond (x, z), onderkant y; naast elkaar langs `langs`,
    roze binnenkant naar `facing`. Ze worden in S.oren bewaard en door knabbel_render getekend."""
    if not hasattr(S, "oren"):
        S.oren = []
    for k in (-afstand, afstand):
        ox, oz = (x + k, z) if langs == "x" else (x, z + k)
        S.oren.append((ox, oz, y, facing, sc))


def zadeldak(S, x1, z1, x2, z2, y, dak="dak_bruin", nok="x", over=1, gevel=None, oren=True, gezicht=True,
             gevelblok=None, voor=None):
    """Zadeldak over de rechthoek x1..x2, z1..z2 (muur-buitenmaten); y = eerste laag boven de muur.
    nok = 'x' (nok loopt oost-west) of 'z'. gevel = blok voor de driehoek-gevels (standaard leem).
    voor = 'east'/'west' (bij nok x) of 'north'/'south' (bij nok z): die gevel krijgt het guh-gezichtje en
    de oortjes op het dak erboven ("het huis is een guh-hoofd").
    Geeft de nokhoogte terug."""
    gevel = gevel or P["leem"]
    if nok == "x":
        a1, a2 = z1 - over, z2 + over          # dwarsrichting
        l1, l2 = x1 - over, x2 + over          # langsrichting
    else:
        a1, a2 = x1 - over, x2 + over
        l1, l2 = z1 - over, z2 + over
    breed = a2 - a1 + 1
    lagen = breed // 2
    for i in range(lagen):
        yy = y + i
        lo, hi = a1 + i, a2 - i
        for l in range(l1, l2 + 1):
            if nok == "x":
                S.set(l, yy, lo, stair_s(dak, "south"), roof=True)
                S.set(l, yy, hi, stair_s(dak, "north"), roof=True)
            else:
                S.set(lo, yy, l, stair_s(dak, "east"), roof=True)
                S.set(hi, yy, l, stair_s(dak, "west"), roof=True)
        # gevels (binnen de muurmaten)
        for a in range(max(lo + 1, (z1 if nok == "x" else x1)), min(hi - 1, (z2 if nok == "x" else x2)) + 1):
            for l in ((x1, x2) if nok == "x" else (z1, z2)):
                if nok == "x":
                    S.set(l, yy, a, gevelblok or gevel, roof=True)
                else:
                    S.set(a, yy, l, gevelblok or gevel, roof=True)
    top = y + lagen
    if breed % 2 == 1:
        mid = a1 + lagen
        for l in range(l1, l2 + 1):
            if nok == "x":
                S.set(l, top, mid, sl(DAK_SLAB[dak]), roof=True)
            else:
                S.set(mid, top, l, sl(DAK_SLAB[dak]), roof=True)
        nokmid = mid
    else:
        nokmid = a1 + lagen - 0.5
        top -= 1
    # gezichtje in de voorgevel onder de nok, oortjes op de dakhelling erboven
    if voor is None:
        voor = "east" if nok == "x" else "south"
    m = int(round(nokmid))
    gy = y + max(0, lagen - 3)          # daar is de gevel nog ~5 breed: gezichtje goed zichtbaar
    if gezicht and breed >= 7:
        if nok == "x":
            gx = x2 if voor == "east" else x1
            S.set(gx, gy, m, P["gezicht_hout"] + f"[facing={voor},stemming=0]", roof=True)
        else:
            gz = z2 if voor == "south" else z1
            S.set(m, gy, gz, P["gezicht_hout"] + f"[facing={voor},stemming=0]", roof=True)
    if oren:
        k = 1 if lagen <= 4 else 2           # afstand vanaf de nok over de helling
        oy = top - k + (1 if breed % 2 == 1 else 0)
        sc = 1.3 if lagen <= 4 else 1.7
        if nok == "x":
            lx = (l2 - 1) if voor == "east" else (l1 + 1)
            oortjes(S, lx + 0.5, oy, nokmid + 0.5, voor, afstand=k + 0.3, langs="z", sc=sc)
        else:
            lz = (l2 - 1) if voor == "south" else (l1 + 1)
            oortjes(S, nokmid + 0.5, oy, lz + 0.5, voor, afstand=k + 0.3, langs="x", sc=sc)
    return top


def kegeldak(S, cx, cz, r, y, dak="dak_lei", oren=True, spits=None, rond=True, steil=2, facing="south"):
    """Spits torendak rond (cx, cz): r = straal incl. overstek, steil = lagen per ring (2 = steil, 1 = 45 graden).
    rond=True volgt een cirkel (voor ronde torens), anders vierkant. Oortjes bovenop, roze kant naar `facing`."""
    def binnen(x, z, rr):
        return (math.hypot(x - cx, z - cz) <= rr + 0.35) if rond else max(abs(x - cx), abs(z - cz)) <= rr
    yy = y
    rr = r
    while rr >= 0.5:
        for k in range(steil):
            for x in range(int(cx - rr - 1), int(cx + rr + 2)):
                for z in range(int(cz - rr - 1), int(cz + rr + 2)):
                    if not binnen(x, z, rr):
                        continue
                    rand = not (binnen(x - 1, z, rr) and binnen(x + 1, z, rr) and binnen(x, z - 1, rr) and binnen(x, z + 1, rr))
                    if not rand:
                        S.set(x, yy, z, DAK_BLOK[dak], roof=True)
                        continue
                    if k < steil - 1:
                        S.set(x, yy, z, DAK_BLOK[dak], roof=True)
                        continue
                    dx, dz = x - cx, z - cz
                    if abs(dz) >= abs(dx):
                        S.set(x, yy, z, stair_s(dak, "south" if dz < 0 else "north"), roof=True)
                    else:
                        S.set(x, yy, z, stair_s(dak, "east" if dx < 0 else "west"), roof=True)
            yy += 1
        rr -= 1
    S.set(cx, yy, cz, DAK_BLOK[dak], roof=True)
    top = yy + 1
    if spits:
        S.set(cx, top, cz, spits, roof=True)
        top += 1
    if oren:
        oortjes(S, cx + 0.5, top, cz + 0.5, facing, afstand=0.55,
                langs="x" if facing in ("north", "south") else "z", sc=0.8)
    return top


def vakwerk_muren(S, x1, z1, x2, z2, y1, h, leem=None, frame=None, sokkel=None):
    """Muren met stenen sokkel (1 laag), houten hoekstijlen en balk, leem ertussen."""
    leem, frame, sokkel = leem or P["leem"], frame or P["vakwerk"], sokkel or P["sokkel"]
    S.walls(x1, y1, z1, x2, y1, z2, sokkel)
    S.walls(x1, y1 + 1, z1, x2, y1 + h - 1, z2, leem)
    for (x, z) in ((x1, z1), (x1, z2), (x2, z1), (x2, z2)):
        S.fill(x, y1 + 1, z, x, y1 + h - 1, z, frame + "[axis=y]")
    # stijlen om de 3 en bovenbalk
    for x in range(x1 + 3, x2, 3):
        S.fill(x, y1 + 1, z1, x, y1 + h - 1, z1, frame + "[axis=y]")
        S.fill(x, y1 + 1, z2, x, y1 + h - 1, z2, frame + "[axis=y]")
    for z in range(z1 + 3, z2, 3):
        S.fill(x1, y1 + 1, z, x1, y1 + h - 1, z, frame + "[axis=y]")
        S.fill(x2, y1 + 1, z, x2, y1 + h - 1, z, frame + "[axis=y]")
    for x in range(x1, x2 + 1):
        S.set(x, y1 + h - 1, z1, frame + "[axis=x]"); S.set(x, y1 + h - 1, z2, frame + "[axis=x]")
    for z in range(z1, z2 + 1):
        S.set(x1, y1 + h - 1, z, frame + "[axis=z]"); S.set(x2, y1 + h - 1, z, frame + "[axis=z]")
    # binnen vloer
    S.fill(x1 + 1, y1 - 1, z1 + 1, x2 - 1, y1 - 1, z2 - 1, M + "spruce_planks")


def deur(S, x, y, z, facing, roze=True):
    """Deur in de muur op (x, y, z): facing = naar buiten."""
    d = (M + "spruce_door") if not roze else "guhs:roze_lakhout_deur"
    S.set(x, y, z, f"{d}[facing={facing},half=lower,hinge=left,open=false,powered=false]")
    S.set(x, y + 1, z, f"{d}[facing={facing},half=upper,hinge=left,open=false,powered=false]")


def raam(S, x, y, z, facing, luiken=True, glas=None):
    """Raampje van 1 breed in een muur, met roze luikjes ernaast (buitenkant)."""
    S.set(x, y, z, glas or P["glas"])
    if luiken:
        dx, dz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[facing]
        # luikjes als dunne roze plankjes naast het raam, tegen de buitenmuur
        for k in (-1, 1):
            lx, lz = (x + k, z + dz) if dz else (x + dx, z + k)
            S.set(lx, y, lz, f"{M}pink_stained_glass_pane" if False else
                  f"{M}spruce_trapdoor[facing={facing},half=bottom,open=true,powered=false,waterlogged=false]", keep=True)


def bloembak(S, x, y, z):
    S.set(x, y, z, P["roze_bloem"], keep=True)


def boom(S, x, y, z, h=5, r=2.6, log=None, blad=None):
    """GEN: a round leafy tree -> a Guhscape 'boom' (GsBoom.Soort.BOOM), built by the mod."""
    S.bomen.append(("BOOM", x, y, z))


def wilg(S, x, y, z, h=4, r=3.2):
    """GEN: a weeping willow -> a Guhscape 'wilg' (GsBoom.Soort.WILG), built by the mod."""
    S.bomen.append(("WILG", x, y, z))


def den(S, x, y, z, h=7):
    """GEN: a pine -> a Guhscape 'eik' (GsBoom.Soort.EIK, the level-15 tree), built by the mod."""
    S.bomen.append(("EIK", x, y, z))


def hek(S, x1, z1, x2, z2, y, s=M + "spruce_fence", poort=None):
    """Hek langs de rand van een rechthoek; poort = (x, z, facing) voor een hekpoortje."""
    for x in range(x1, x2 + 1):
        for z in range(z1, z2 + 1):
            if x in (x1, x2) or z in (z1, z2):
                S.set(x, y, z, s)
    if poort:
        px, pz, f = poort
        # GEN: open (an open gate has no collision, so the click-to-walk passes: moestuin, oefenveldje)
        S.set(px, y, pz, f"{M}spruce_fence_gate[facing={f},in_wall=false,open=true,powered=false]")


def lantaarnpaal(S, x, y, z):
    S.set(x, y, z, M + "spruce_fence")
    S.set(x, y + 1, z, M + "spruce_fence")
    S.set(x, y + 2, z, M + "lantern[hanging=false,waterlogged=false]")
