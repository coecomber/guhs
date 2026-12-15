"""
Guhscape (Guhs 1.14): Het Guhschool-eiland as a real place in guhs:guhscape (the tutorial island of guhscape/verhaal/GUHSCHOOL.md).

Turns the scene (gs_eiland.py) into what the mod places:
  - structure pieces  src/main/resources/data/guhs/structure/guhscape/guhschool/stuk_<i>_<j>.nbt (4x3 pieces of 40x30x40, every
    cell written, air included, so a rebuild clears the old island);
  - GsGuhschoolData.java (generated, do not edit): pieces, trees (GsBoom kinds), stations, guides, ANCHORS (where the real skill
    objects of the other agents go), the start tile, the jetty, the boat's box and a few key blocks.
On the way it reuses the Knabbelstede generator (tools/guhscape/stad/maak_knabbelstede.py): the guh ears become guhs:dakoortje,
the "halve stapjes" pass, the settling pass, the walking rules of kern/GsPad, the NBT writer and the block-id check.
It also writes a top-down map (guhscape/rapporten/g3_guhschool_shots/kaart_guhschool.png) and checks that every guide, every
standable anchor and the end of the jetty can be reached on foot from the start tile.

Run from the project root (standalone, never through make_resources.py):
    python tools/guhscape/guhschool/maak_guhschool.py            (writes everything)
    python tools/guhscape/guhschool/maak_guhschool.py --check    (only the checks + the map, writes no pieces)
Texts (guide names, lines, commands): python tools/features/guhscape_guhschool.py
"""
import os
import sys
from collections import Counter

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "..", "stad"))
import maak_knabbelstede as MK  # noqa: E402
import gs_eiland as E  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, "..", "..", ".."))
OUT_NBT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "guhscape", "guhschool")
OUT_JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "guhscape", "guhschool", "GsGuhschoolData.java")
KAART_PNG = os.path.abspath(os.path.join(ROOT, "..", "guhscape", "rapporten", "g3_guhschool_shots", "kaart_guhschool.png"))
STUK = 40

# plants etc. on the island that have no collision (the walking check)
MK.GEEN |= {"fern", "allium", "azure_bluet", "lily_of_the_valley", "brown_mushroom", "red_mushroom", "seagrass", "pink_candle",
            "white_candle", "white_carpet", "rail", "amethyst_cluster", "oxeye_daisy"}
MK.GEEN -= {"white_carpet"}   # (a carpet has a 1/16 top: it is a floor, keep it solid for the check)


def stapjes(S, L):
    """Halve stapjes on the island (MK.stapjes with the island's size)."""
    gedaan = []
    X, _, Z = S.v.shape
    for x in range(1, X - 1):
        for z in range(1, Z - 1):
            a = MK.vloer(S, L, x, z)
            if a is None:
                continue
            ya, ba = a
            for (dx, dz), f in MK.RICHTING.items():
                b = MK.vloer(S, L, x + dx, z + dz)
                if b is None or b[0] != ya + 1:
                    continue
                yb, bb = b
                if MK.botsing(ba) < 0.9 or MK.botsing(bb) < 0.9 or "_stairs" in ba or "_stairs" in bb:
                    continue
                ka, kb = MK.kaal(ba), MK.kaal(bb)
                if not MK.stap_op_route(ka, kb):
                    continue
                if kb in MK.TRAP_VAN:
                    S.set(x + dx, yb - 1, z + dz, MK.V_trap(MK.TRAP_VAN[kb], f))
                    gedaan.append((x + dx, yb - 1, z + dz))
                    L.ververs()
    return gedaan


def volle_stappen(S, L):
    uit = []
    X, _, Z = S.v.shape
    for x in range(1, X - 1):
        for z in range(1, Z - 1):
            a = MK.vloer(S, L, x, z)
            if a is None:
                continue
            for (dx, dz) in ((1, 0), (0, 1), (-1, 0), (0, -1)):
                b = MK.vloer(S, L, x + dx, z + dz)
                if b is None or b[0] != a[0] + 1:
                    continue
                if L.standY(x + dx, b[0], z + dz) - L.standY(x, a[0], z) < 0.99:
                    continue
                if MK.stap_op_route(MK.kaal(a[1]), MK.kaal(b[1])):
                    uit.append((x, z, dx, dz, a[1], b[1]))
    return uit


def kaart(S, L, bereikt, pad):
    """Top-down map PNG (4 px per block) with the guides (pink), anchors (yellow), start (green), unreachable land (red dots)."""
    try:
        from PIL import Image, ImageDraw
    except ImportError:
        print("no PIL: no map")
        return
    X, Y, Z = S.v.shape
    K = 4
    img = Image.new("RGB", (X * K, Z * K), (30, 30, 30))
    d = ImageDraw.Draw(img)
    kleur = {"grass_block": (96, 150, 62), "water": (52, 96, 190), "sand": (222, 210, 160), "dirt_path": (160, 130, 80),
             "coarse_dirt": (120, 90, 60), "gravel": (130, 125, 120), "stone": (125, 125, 125), "andesite": (135, 135, 135),
             "cobblestone": (110, 110, 110), "stone_bricks": (120, 120, 125), "polished_andesite": (150, 150, 152),
             "spruce_planks": (115, 85, 50), "dirt": (120, 85, 55), "farmland": (90, 60, 35), "barrier": (30, 30, 30),
             "oak_leaves": (60, 120, 40), "pink_wool": (240, 150, 186), "white_wool": (240, 240, 240)}
    for x in range(X):
        for z in range(Z):
            top = None
            for y in range(Y - 1, -1, -1):
                b = S.get(x, y, z)
                if b != "minecraft:air":
                    top = (y, MK.kaal(b).split(":")[1])
                    break
            if top is None:
                continue
            y, n = top
            c = kleur.get(n)
            if c is None:
                if "dakpan_roze" in n or n == "dakoortje":
                    c = (230, 140, 175)
                elif "stairs" in n or "slab" in n or "planks" in n or "log" in n or "fence" in n:
                    c = (110, 80, 50)
                elif "brick" in n or "tuff" in n or "deepslate" in n:
                    c = (95, 95, 100)
                else:
                    c = (170, 170, 140)
            f = 0.8 + 0.03 * (y - E.G)
            c = tuple(max(0, min(255, int(v * f))) for v in c)
            d.rectangle([x * K, z * K, x * K + K - 1, z * K + K - 1], fill=c)
    for (_, x, y, z) in S.bomen:
        d.ellipse([x * K - 8, z * K - 8, x * K + 12, z * K + 12], fill=(40, 100, 35), outline=(20, 60, 20))
    for (aid, st, x, z, dy, wat) in E.ANKERS:
        d.rectangle([x * K, z * K, x * K + 3, z * K + 3], outline=(255, 230, 0))
    for (gid, st, x, z, yaw) in E.GIDSEN:
        d.ellipse([x * K - 3, z * K - 3, x * K + 6, z * K + 6], fill=(255, 120, 200), outline=(80, 0, 40))
    sx, sz = E.START
    d.rectangle([sx * K - 2, sz * K - 2, sx * K + 5, sz * K + 5], outline=(0, 255, 0), width=2)
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    img.save(pad)
    print("map:", pad)


def schrijf_java(S, L, stukken, gidsen, ankers, start, steiger_eind, sleutels):
    r = []
    q = '"'
    r.append("package nl.juiced.guhs.feature.guhscape.guhschool;")
    r.append("")
    r.append("/**")
    r.append(" * GENERATED by tools/guhscape/guhschool/maak_guhschool.py: do not edit (regenerate instead). Het Guhschool-eiland in scene")
    r.append(" * coordinates (x east 0..159, y up 0..29 with the grass top at y 6, z south 0..119); {@link GsGuhschool} turns them into world")
    r.append(" * positions. The ANKERS are where the real skill objects of the other agents go (see guhscape/rapporten/RAPPORT_g3_guhschool.md).")
    r.append(" */")
    r.append("public final class GsGuhschoolData {")
    r.append(f"    public static final int BREED = {E.NX}, HOOG = {E.NY}, DIEP = {E.NZ}, STUK = {STUK}, GRAS_Y = {E.G};")
    r.append("    /** The pieces (data/guhs/structure/guhscape/guhschool/&lt;naam&gt;.nbt) and their scene x, z. */")
    r.append("    public static final String[] STUKKEN = {" + ", ".join(f'"{n}"' for n, _, _ in stukken) + "};")
    r.append("    public static final int[][] STUK_PLEK = {" + ", ".join(f"{{{x}, {z}}}" for _, x, z in stukken) + "};")
    r.append("    /** The trees: kind (GsBoom.Soort name), trunk x, y (lowest log), z. */")
    r.append("    public static final String[] BOOM_SOORT = {" + ", ".join(f'"{b[0]}"' for b in S.bomen) + "};")
    r.append("    public static final int[][] BOOM_PLEK = {" + ", ".join(f"{{{b[1]}, {b[2]}, {b[3]}}}" for b in S.bomen) + "};")
    r.append("    /** The stations in route order (lang gui.guhs.guhscape.guhschool.station.&lt;id&gt;). */")
    r.append("    public static final String[] STATION_ID = {" + ", ".join(f'"{s[0]}"' for s in E.STATIONS) + "};")
    r.append("    /** The guides: id (lang gui.guhs.guhscape.guhschool.gids.&lt;id&gt;), station, feet tile x, y, z, yaw. */")
    r.append("    public static final String[] GIDS_ID = {" + ", ".join(f'"{g[0]}"' for g in gidsen) + "};")
    r.append("    public static final String[] GIDS_STATION = {" + ", ".join(f'"{g[1]}"' for g in gidsen) + "};")
    r.append("    public static final int[][] GIDS_PLEK = {" + ", ".join(f"{{{g[2]}, {g[3]}, {g[4]}}}" for g in gidsen) + "};")
    r.append("    public static final float[] GIDS_YAW = {" + ", ".join(f"{float(g[5])}f" for g in gidsen) + "};")
    r.append("    /**")
    r.append("     * ANCHORS for the skill agents / the lead: id, station, scene x, y (feet level above the object's ground, or the object")
    r.append("     * itself), z, and what belongs there. {@link GsGuhschool#anker(String)} gives the world position.")
    r.append("     */")
    r.append("    public static final String[] ANKER_ID = {" + ", ".join(f'"{a[0]}"' for a in ankers) + "};")
    r.append("    public static final String[] ANKER_STATION = {" + ", ".join(f'"{a[1]}"' for a in ankers) + "};")
    r.append("    public static final int[][] ANKER_PLEK = {" + ", ".join(f"{{{a[2]}, {a[3]}, {a[4]}}}" for a in ankers) + "};")
    r.append("    public static final String[] ANKER_WAT = {" + ", ".join(q + a[5].replace('"', "'") + q for a in ankers) + "};")
    r.append("    /** The start tile of a newcomer (feet) on the schoolplein, and the yaw to face (Juf Wijsvinger). */")
    r.append(f"    public static final int[] START = {{{start[0]}, {start[1]}, {start[2]}}};")
    r.append(f"    public static final float START_YAW = {E.START_YAW}f;")
    r.append("    /** The end of the jetty (feet), where you board the boat. */")
    r.append(f"    public static final int[] STEIGER = {{{steiger_eind[0]}, {steiger_eind[1]}, {steiger_eind[2]}}};")
    r.append("    /** The boat's box (x1, y1, z1, x2, y2, z2, inclusive): clicking a block in it gives \"Instappen\". */")
    r.append("    public static final int[] BOOT = {" + ", ".join(str(v) for v in E.BOOT) + "};")
    r.append("    /** Key blocks for the checks: x, y, z and the block id that must be there. */")
    r.append("    public static final int[][] SLEUTEL_PLEK = {" + ", ".join(f"{{{s[0]}, {s[1]}, {s[2]}}}" for s in sleutels) + "};")
    r.append("    public static final String[] SLEUTEL_BLOK = {" + ", ".join(f'"{s[3]}"' for s in sleutels) + "};")
    r.append("")
    r.append("    private GsGuhschoolData() {")
    r.append("    }")
    r.append("}")
    os.makedirs(os.path.dirname(OUT_JAVA), exist_ok=True)
    with open(OUT_JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(r) + "\n")


def main():
    alleen_check = "--check" in sys.argv
    S = E.bouw()
    oren, mis = MK.dakoortjes(S)
    print(f"scene: {len(S.pal)} block states, {len(S.bomen)} trees, {oren} dakoortjes ({len(mis)} without a roof: {mis[:5]})")
    L = MK.Loop(S)
    trappen = stapjes(S, L)
    print(f"halve stapjes: {len(trappen)} stairs")
    print("settled: %d dirt paths under a block -> dirt, %d bare dirt tops -> grass" % MK.bezink(S))
    L = MK.Loop(S)
    rest = volle_stappen(S, L)
    print(f"full-block rises left on routes: {len(rest)}" + (f" e.g. {rest[:6]}" if rest else ""))

    guhs, mc = MK.bekende_blokken()
    guhs.add("guhs:dakoortje")
    onbekend = sorted({MK.kaal(b) for b in S.pal if MK.kaal(b) not in guhs and MK.kaal(b) not in mc})
    if not mc:
        print("WARNING: no 26.1.2 client jar found, vanilla ids not checked")
        onbekend = [b for b in onbekend if b.startswith("guhs:")]
    print("unknown block ids:", onbekend or "none")

    start = L.grond(*E.START)
    assert start is not None, "start tile not standable"
    bereikt = L.bereik(start)
    print(f"walk: {len(bereikt)} tiles reachable from the start tile {start}")
    fout = 0
    gidsen = []
    for (gid, stn, x, z, yaw) in E.GIDSEN:
        t = L.grond(x, z)
        # the player talks from a tile next to the guide: one of the 4 neighbours must be reachable
        ok = t is not None and any((t[0] + dx, t[1] + dy, t[2] + dz) in bereikt
                                   for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) for dy in (0, 1, -1))
        fout += 0 if ok else 1
        print(f"  {'ok ' if ok else 'NOT'} gids {gid:24s} {t}")
        if t is not None:
            gidsen.append((gid, stn, t[0], t[1], t[2], yaw))
    ankers = []
    for (aid, stn, x, z, dy, wat) in E.ANKERS:
        y = E.G + dy
        # reachable = the anchor tile itself or a tile within 2 (objects are clicked from beside them, the bank chest over its counter)
        buren = [(x + dx, yy, z + dz) for dx in range(-2, 3) for dz in range(-2, 3) for yy in range(E.G, E.G + 4)]
        ok = any(b in bereikt for b in buren)
        if not ok:
            fout += 1
        print(f"  {'ok ' if ok else 'NOT'} anker {aid:24s} ({x}, {y}, {z}) {wat[:50]}")
        ankers.append((aid, stn, x, y, z, wat))
    se = L.grond(39, 9)
    ok = se is not None and se in bereikt
    fout += 0 if ok else 1
    print(f"  {'ok ' if ok else 'NOT'} steiger-eind {se}")
    # unreachable grass on the island (only a hint)
    los = 0
    for x in range(E.NX):
        for z in range(E.NZ):
            if E.land(x, z):
                t = L.grond(x, z)
                if t is not None and t not in bereikt:
                    los += 1
    print(f"standable island tiles NOT reachable from the start: {los}")
    kaart(S, L, bereikt, KAART_PNG)

    sleutels = []
    for (x, y, z) in ((121, E.G + 14, 74), (120, E.G + 1, 48), (132, E.G + 1, 44), (35, E.WAT + 3, 10), (50, E.G + 1, 76)):
        sleutels.append((x, y, z, MK.kaal(S.get(x, y, z))))
    print("key blocks:", sleutels)
    if onbekend or fout or rest:
        print(f"CHECK FAILED: {len(onbekend)} unknown ids, {fout} unreachable, {len(rest)} full steps")
        if not alleen_check:
            sys.exit(1)
    if alleen_check:
        return

    stukken = []
    totaal = 0
    old = MK.STUK
    MK.STUK = STUK
    for i in range(E.NX // STUK):
        for j in range(E.NZ // STUK):
            naam = f"stuk_{i}_{j}"
            n, p = MK.schrijf_stuk(S, i * STUK, j * STUK, os.path.join(OUT_NBT, naam + ".nbt"))
            totaal += n
            stukken.append((naam, i * STUK, j * STUK))
            print(f"wrote {naam}.nbt: {n} cells, {p} states")
    MK.STUK = old
    schrijf_java(S, L, stukken, gidsen, ankers, start, se, sleutels)
    print(f"wrote {os.path.relpath(OUT_JAVA, ROOT)}: {len(S.bomen)} trees, {len(gidsen)} guides, {len(ankers)} anchors; {totaal} cells")


if __name__ == "__main__":
    main()
