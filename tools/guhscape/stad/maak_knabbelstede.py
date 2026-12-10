"""
Guhscape (Guhs 1.14): Knabbelstede, the starter town, as a real place in guhs:guhscape.

Turns the approved concept scene (guhscape/renders/_bron/knabbelstede.py; generator copy ks_scene.py + ks_bouw.py, changes
marked "GEN:") into what the mod places:
  - structure pieces  src/main/resources/data/guhs/structure/guhscape/knabbelstede/stuk_<i>_<j>.nbt (3x3 pieces of 50x44x50,
    every cell written, air included, so a rebuild clears the old town);
  - GsKnabbelstedeData.java (generated, do not edit): the pieces, the trees (GsBoom kinds), the NPC spots, the animals, the
    chicken pen, the respawn tile and a few key blocks for the checks.
On the way it
  - turns the render's loose ear quads into the block guhs:dakoortje (facing = where the pink inside looks, kleur lila/roze);
  - leaves the trees out (the mod builds them as GsBoom: choppable, stump, regrowth);
  - runs a "halve stapjes" pass: on built routes (paths, squares, bridges, quays, entrances) every 1-block rise becomes a stair;
  - checks the walking (the POC rules of kern/GsPad: feet + head free, floor top 0.4..1.0, max 1 block up or down, no corner
    cutting) from the respawn tile to every NPC and to the two roads out, and checks every block id against the assets.

Run from the project root (standalone, never through make_resources.py):
    python tools/guhscape/stad/maak_knabbelstede.py            (writes everything)
    python tools/guhscape/stad/maak_knabbelstede.py --check    (only the checks, writes nothing)
Assets of the dakoortje block + the town's texts: python tools/features/guhscape_stad.py
"""
import gzip
import math
import os
import struct
import sys
import zipfile
from collections import Counter, deque

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import ks_scene as K  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, "..", "..", ".."))
OUT_NBT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "guhscape", "knabbelstede")
OUT_JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "guhscape", "stad", "GsKnabbelstedeData.java")
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets")
MC_JAR = os.path.join(os.environ.get("APPDATA", ""), "PrismLauncher", "libraries", "com", "mojang", "minecraft", "26.1.2",
                      "minecraft-26.1.2-client.jar")
DATA_VERSION = 4790          # MC 26.1.2 (version.json world_version): the names below are 26.1 names, no DataFixer needed
STUK = 50                    # piece size (x and z); 150 = 3 x 50
G = K.G                      # scene y of the grass top (world y = scene y + Y0 in the mod: 6 -> 63)

# ---------------------------------------------------------------------------------------------------------------------------
# the NPCs (NAMEN.md / verhaal/VERHAAL.md) at their spots (scene x, z; feet on the ground there), facing (MC yaw: 0 = south)
# ---------------------------------------------------------------------------------------------------------------------------
NPCS = [
    # id, scene x, z, yaw, where
    ("hertog_goedhart", 111, 48, 0, "binnenplaats van de Hertogsburcht, voor de hal"),
    ("juf_snuitje", 117, 51, 0, "bij de burchtpoort (binnen)"),
    ("kok_puddingbeen", 84, 68, 0, "voor het Kookhuis"),
    ("pastoor_prevel", 54, 89, 180, "voor de torendeur van het Kerkje van Sint-Hooi"),
    ("koopman_allesheb", 94, 77, 90, "achter de kraam van Alles-en-Nog-Wat"),
    ("oma_opraap", 63, 110, 180, "voor Het Terugvindhuisje, achter het kerkje"),
    ("boerin_kluwen", 44, 37, 90, "bij de scheerstal aan de Schapenwei"),
]
RESPAWN = (114, 50)            # the inner courtyard of the Hertogsburcht (KAART: "In de binnenplaats respawn je")
RESPAWN_YAW = 180.0            # facing north, toward the hall
HOK = (81, 52, 3, 8)           # the Kippenhof's GsKip pen: middle x, z, half size, how many chickens
UITGANGEN = {"oostweg": (149, 71), "zuidweg": (86, 149)}


# ---------------------------------------------------------------------------------------------------------------------------
# block strings
# ---------------------------------------------------------------------------------------------------------------------------
def ontleed(s):
    """'minecraft:oak_fence[a=b]' -> ('minecraft:oak_fence', {'a': 'b'})."""
    if "[" not in s:
        return s, {}
    naam, rest = s.split("[", 1)
    props = {}
    for kv in rest.rstrip("]").split(","):
        if kv:
            k, v = kv.split("=")
            props[k] = v
    return naam, props


def kaal(s):
    return s.split("[", 1)[0]


# ---------------------------------------------------------------------------------------------------------------------------
# collision (the shapes that matter for kern/GsPad: none, or its top in blocks)
# ---------------------------------------------------------------------------------------------------------------------------
GEEN = {"air", "short_grass", "tall_grass", "dandelion", "poppy", "cornflower", "pink_petals", "sugar_cane", "wheat", "carrots",
        "potatoes", "beetroots", "roze_graan_plant", "dakoortje", "hoogvads_vaandel_boven", "hoogvads_vaandel_onder"}
PAD_TOP = {"dirt_path", "farmland"}


def botsing(s):
    """None = no collision; else the top of the collision shape (blocks)."""
    naam, p = ontleed(s)
    n = naam.split(":")[1]
    if n in GEEN or n == "water":
        return None
    if n.endswith("_fence_gate"):
        return None if p.get("open") == "true" else 1.5
    if n.endswith("_fence") or n.endswith("_wall"):
        return 1.5
    if n.endswith("_slab") or n.endswith("_plaat"):
        return 0.5 if p.get("type", "bottom") == "bottom" else 1.0
    if n in PAD_TOP:
        return 0.9375
    if n == "lily_pad":
        return 0.09375
    if n == "campfire":
        return 0.4375
    if n == "lantern":
        return 0.5625 if p.get("hanging") != "true" else 0.5
    return 1.0


def water(s):
    return kaal(s) == "minecraft:water"


class Loop:
    """The walking rules of kern/GsPad on the voxel volume (feet tiles)."""

    def __init__(self, S):
        self.S = S
        X, Y, Z = S.v.shape
        self.X, self.Y, self.Z = X, Y, Z
        self.cache = {}
        self.bots = [botsing(b) for b in S.pal]
        self.nat = [water(b) for b in S.pal]

    def ververs(self):
        self.bots = [botsing(b) for b in self.S.pal]
        self.nat = [water(b) for b in self.S.pal]

    def _i(self, x, y, z):
        if not (0 <= x < self.X and 0 <= y < self.Y and 0 <= z < self.Z):
            return 0
        return int(self.S.v[x, y, z])

    def vrij(self, x, y, z):
        i = self._i(x, y, z)
        return self.bots[i] is None and not self.nat[i]

    def staanbaar(self, x, y, z):
        if not (self.vrij(x, y, z) and self.vrij(x, y + 1, z)):
            return False
        t = self.bots[self._i(x, y - 1, z)]
        return t is not None and 0.4 <= t <= 1.0

    def standY(self, x, y, z):
        t = self.bots[self._i(x, y - 1, z)]
        return y if t is None else y - 1 + t

    def stap(self, x, y, z, dx, dz):
        if dx and dz:
            if self.stap(x, y, z, dx, 0) is None or self.stap(x, y, z, 0, dz) is None:
                return None
        hier = self.standY(x, y, z)
        for dy in (0, 1, -1):
            q = (x + dx, y + dy, z + dz)
            if self.staanbaar(*q) and abs(self.standY(*q) - hier) <= 1.01:
                if dy == 1 and not self.vrij(x, y + 2, z):
                    continue
                return q
        return None

    def grond(self, x, z, y=None):
        """The standable tile in column (x, z) nearest to y (default: the scene ground + 1)."""
        y = G + 1 if y is None else y
        for dy in (0, 1, -1, 2, -2, 3, -3):
            if self.staanbaar(x, y + dy, z):
                return (x, y + dy, z)
        return None

    def bereik(self, start):
        gezien = {start}
        rij = deque([start])
        while rij:
            t = rij.popleft()
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    if dx == 0 and dz == 0:
                        continue
                    q = self.stap(*t, dx, dz)
                    if q is not None and q not in gezien:
                        gezien.add(q)
                        rij.append(q)
        return gezien


# ---------------------------------------------------------------------------------------------------------------------------
# post passes on the scene
# ---------------------------------------------------------------------------------------------------------------------------
KLEUR_ROZE = {1, 4, 6, 9, 12, 15}     # which ear pairs (in building order) are pink; the rest lila


def dakoortjes(S):
    """The render's ear quads (S.oren: x, z, y bottom, facing, scale) -> guhs:dakoortje blocks on the roof below them."""
    gezet, mis = 0, []
    for i, (x, z, y, facing, sc) in enumerate(S.oren):
        bx, bz = int(math.floor(x)), int(math.floor(z))
        kleur = "roze" if (i // 2) in KLEUR_ROZE else "lila"
        y0 = int(math.floor(y + 0.01))
        # the first air cell above the highest block at or below the ear's bottom (+1: the ear may hang a bit above a slab)
        plek = None
        for yy in range(min(S.v.shape[1] - 1, y0 + 1), 0, -1):
            if not S.is_air(bx, yy - 1, bz):
                if S.is_air(bx, yy, bz):
                    plek = yy
                break
        if plek is None:
            mis.append((bx, bz, y0))
            continue
        S.set(bx, plek, bz, f"guhs:dakoortje[facing={facing},kleur={kleur}]", roof=True)
        gezet += 1
    return gezet, mis


def bezink(S):
    """What the game itself would change after placing: a dirt path (or farmland) with a solid block on it becomes dirt; bare dirt
    with open air above grows grass (grass spreads). Done here, so the piece and the settled world are the same."""
    pad, gras = 0, 0
    X, Y, Z = S.v.shape
    for x in range(X):
        for z in range(Z):
            for y in range(0, Y - 1):
                b = kaal(S.get(x, y, z))
                boven = S.get(x, y + 1, z)
                if b in ("minecraft:dirt_path", "minecraft:farmland") and botsing(boven) is not None:
                    S.set(x, y, z, "minecraft:dirt")
                    pad += 1
                elif b == "minecraft:dirt" and kaal(boven) == "minecraft:air" and any(kaal(S.get(x + dx, y, z + dz)) == "minecraft:grass_block"
                                                                                      for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    S.set(x, y, z, "minecraft:grass_block[snowy=false]")
                    gras += 1
    return pad, gras


def suikerriet(S):
    """Sugar cane only survives with water right beside (not diagonal) the block it stands on, at that block's height. The render
    put reeds on the banks one block above the water: in the game they pop off. Keep only the ones that survive."""
    weg = 0
    X, Y, Z = S.v.shape
    for x in range(X):
        for z in range(Z):
            for y in range(1, Y - 1):
                if kaal(S.get(x, y, z)) != "minecraft:sugar_cane" or kaal(S.get(x, y - 1, z)) == "minecraft:sugar_cane":
                    continue
                ok = any(water(S.get(x + dx, y - 1, z + dz)) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                if not ok:
                    yy = y
                    while kaal(S.get(x, yy, z)) == "minecraft:sugar_cane":
                        S.set(x, yy, z, "minecraft:air")
                        yy += 1
                        weg += 1
    return weg


ROUTE = {"minecraft:dirt_path", "minecraft:coarse_dirt", "minecraft:gravel", "minecraft:stone_bricks", "minecraft:polished_andesite",
         "minecraft:andesite", "minecraft:cobblestone", "minecraft:mossy_cobblestone", "minecraft:spruce_planks",
         "minecraft:stripped_spruce_log"}
TRAP_VAN = {"minecraft:stone_bricks": "minecraft:stone_brick_stairs", "minecraft:polished_andesite": "minecraft:polished_andesite_stairs",
            "minecraft:andesite": "minecraft:andesite_stairs", "minecraft:cobblestone": "minecraft:cobblestone_stairs",
            "minecraft:mossy_cobblestone": "minecraft:mossy_cobblestone_stairs", "minecraft:spruce_planks": "minecraft:spruce_stairs"}
GROND = {"minecraft:grass_block", "minecraft:dirt", "minecraft:sand", "minecraft:mud"} | ROUTE


def stap_op_route(laag, hoog):
    """Is a rise from block `laag` up to block `hoog` a step on a built route? The higher block is route material, or the lower one
    is and the higher one is plain ground (a path head). Deco beside a path (hay, barrels, benches) is not a step."""
    return hoog in ROUTE or (laag in ROUTE and hoog in GROND)


RICHTING = {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}


def vloer(S, L, x, z):
    """The walkable floor of a column near the ground: (feet y, floor block) or None (the highest standable tile up to G+4)."""
    for y in range(G + 4, G - 2, -1):
        if L.staanbaar(x, y, z):
            return y, S.get(x, y - 1, z)
    return None


def stapjes(S, L):
    """Halve stapjes (tools/vadsrijk/LEESMIJ_BOUWREGELS.md 3): every full-block rise on a built route becomes a stair. First choice:
    the higher block itself becomes a stair of its material (never adds height); else a stair on the lower block (spruce for a dirt
    path, the route's own material otherwise), only with headroom. Natural ground (grass to grass) keeps its steps."""
    gedaan = []
    for x in range(1, K.N - 1):
        for z in range(1, K.N - 1):
            a = vloer(S, L, x, z)
            if a is None:
                continue
            ya, ba = a
            for (dx, dz), f in RICHTING.items():
                b = vloer(S, L, x + dx, z + dz)
                if b is None:
                    continue
                yb, bb = b
                if yb != ya + 1:
                    continue
                if botsing(ba) < 0.9 or botsing(bb) < 0.9 or "_stairs" in ba or "_stairs" in bb or "_trap" in bb:
                    continue    # (only full block to full block; a slab or stair is already half)
                ka, kb = kaal(ba), kaal(bb)
                if not stap_op_route(ka, kb):
                    continue
                if kb in TRAP_VAN:
                    # the higher block becomes a stair, its low side toward the lower tile
                    S.set(x + dx, yb - 1, z + dz, V_trap(TRAP_VAN[kb], f))
                    gedaan.append(("hoog", x + dx, yb - 1, z + dz, TRAP_VAN[kb]))
                elif L.vrij(x, ya + 1, z) and L.vrij(x, ya + 2, z):
                    mat = TRAP_VAN.get(ka, "minecraft:spruce_stairs")
                    S.set(x, ya, z, V_trap(mat, f))
                    S.set(x, ya + 1, z, "minecraft:air")   # (a flower or grass tuft on the new step goes)
                    S.set(x, ya + 2, z, "minecraft:air")
                    gedaan.append(("laag", x, ya, z, mat))
                else:
                    continue
                L.ververs()
    return gedaan


def V_trap(naam, facing):
    return f"{naam}[facing={facing},half=bottom,shape=straight,waterlogged=false]"


def volle_stappen(S, L):
    """Audit: full-block rises left on built routes (between two walkable tiles, at least one on a route block)."""
    uit = []
    for x in range(1, K.N - 1):
        for z in range(1, K.N - 1):
            a = vloer(S, L, x, z)
            if a is None:
                continue
            for (dx, dz) in ((1, 0), (0, 1), (-1, 0), (0, -1)):
                b = vloer(S, L, x + dx, z + dz)
                if b is None or b[0] != a[0] + 1:
                    continue
                if L.standY(x + dx, b[0], z + dz) - L.standY(x, a[0], z) < 0.99:
                    continue
                if stap_op_route(kaal(a[1]), kaal(b[1])):
                    uit.append((x, z, dx, dz, a[1], b[1]))
    return uit


# ---------------------------------------------------------------------------------------------------------------------------
# checks: block ids
# ---------------------------------------------------------------------------------------------------------------------------
def bekende_blokken():
    guhs = set()
    d = os.path.join(ASSETS, "guhs", "blockstates")
    for f in os.listdir(d):
        if f.endswith(".json"):
            guhs.add("guhs:" + f[:-5])
    mc = set()
    if os.path.exists(MC_JAR):
        with zipfile.ZipFile(MC_JAR) as z:
            for n in z.namelist():
                if n.startswith("assets/minecraft/blockstates/") and n.endswith(".json"):
                    mc.add("minecraft:" + n.rsplit("/", 1)[1][:-5])
    return guhs, mc


# ---------------------------------------------------------------------------------------------------------------------------
# NBT
# ---------------------------------------------------------------------------------------------------------------------------
class NbtLijst(list):
    def __init__(self, tag, items):
        super().__init__(items)
        self.tag = tag


def _soort(v):
    if isinstance(v, bool):
        return 1
    if isinstance(v, int):
        return 3
    if isinstance(v, float):
        return 6
    if isinstance(v, str):
        return 8
    if isinstance(v, NbtLijst):
        return 9
    if isinstance(v, dict):
        return 10
    raise TypeError(v)


def _inhoud(v):
    t = _soort(v)
    if t == 1:
        return struct.pack(">b", int(v))
    if t == 3:
        return struct.pack(">i", v)
    if t == 6:
        return struct.pack(">d", v)
    if t == 8:
        b = v.encode()
        return struct.pack(">H", len(b)) + b
    if t == 9:
        return bytes([v.tag if v else 0]) + struct.pack(">i", len(v)) + b"".join(_inhoud(i) for i in v)
    out = []
    for k, item in v.items():
        kb = k.encode()
        out.append(bytes([_soort(item)]) + struct.pack(">H", len(kb)) + kb + _inhoud(item))
    return b"".join(out) + b"\x00"


def schrijf_stuk(S, x0, z0, pad):
    X, Y, Z = STUK, S.v.shape[1], STUK
    sub = S.v[x0:x0 + X, :, z0:z0 + Z]
    gebruikt = sorted(set(int(i) for i in sub.flatten()))
    pal_index = {i: n for n, i in enumerate(gebruikt)}
    palet = []
    for i in gebruikt:
        naam, props = ontleed(S.pal[i])
        e = {"Name": naam}
        if props:
            e["Properties"] = dict(props)
        palet.append(e)
    blokken = []
    for x in range(X):
        for y in range(Y):
            for z in range(Z):
                blokken.append({"pos": NbtLijst(3, [x, y, z]), "state": pal_index[int(sub[x, y, z])]})
    root = {"DataVersion": DATA_VERSION, "size": NbtLijst(3, [X, Y, Z]), "palette": NbtLijst(10, palet),
            "blocks": NbtLijst(10, blokken), "entities": NbtLijst(10, [])}
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "wb") as f:
        f.write(gzip.compress(b"\x0a\x00\x00" + _inhoud(root), 6))
    return len(blokken), len(palet)


# ---------------------------------------------------------------------------------------------------------------------------
# the Java data class
# ---------------------------------------------------------------------------------------------------------------------------
def schrijf_java(S, L, stukken, bomen, npcs, dieren, sleutels):
    r = []
    r.append("package nl.juiced.guhs.feature.guhscape.stad;")
    r.append("")
    r.append("/**")
    r.append(" * GENERATED by tools/guhscape/stad/maak_knabbelstede.py: do not edit (regenerate instead). Knabbelstede in scene coordinates")
    r.append(" * (x east 0..149, y up 0..43 with the grass top at y 6, z south 0..149); {@link GsStad} turns them into world positions.")
    r.append(" */")
    r.append("public final class GsKnabbelstedeData {")
    r.append(f"    public static final int BREED = {K.N}, HOOG = {S.v.shape[1]}, DIEP = {K.N}, STUK = {STUK}, GRAS_Y = {G};")
    r.append("    /** The pieces (data/guhs/structure/guhscape/knabbelstede/&lt;naam&gt;.nbt) and their scene x, z. */")
    r.append("    public static final String[] STUKKEN = {" + ", ".join(f'"{n}"' for n, _, _ in stukken) + "};")
    r.append("    public static final int[][] STUK_PLEK = {" + ", ".join(f"{{{x}, {z}}}" for _, x, z in stukken) + "};")
    r.append("    /** The trees: kind (GsBoom.Soort name), trunk x, y (lowest log), z. */")
    r.append("    public static final String[] BOOM_SOORT = {" + ", ".join(f'"{b[0]}"' for b in bomen) + "};")
    r.append("    public static final int[][] BOOM_PLEK = {" + ", ".join(f"{{{b[1]}, {b[2]}, {b[3]}}}" for b in bomen) + "};")
    r.append("    /** The NPCs: id (lang gui.guhs.guhscape.stad.npc.&lt;id&gt;), feet tile x, y, z, yaw. */")
    r.append("    public static final String[] NPC_ID = {" + ", ".join(f'"{n[0]}"' for n in npcs) + "};")
    r.append("    public static final int[][] NPC_PLEK = {" + ", ".join(f"{{{n[1]}, {n[2]}, {n[3]}}}" for n in npcs) + "};")
    r.append("    public static final float[] NPC_YAW = {" + ", ".join(f"{float(n[4])}f" for n in npcs) + "};")
    r.append("    /** The animals: kind (koe / schaap / schaap_roze), feet x, y, z (blocks), yaw. */")
    r.append("    public static final String[] DIER_SOORT = {" + ", ".join(f'"{d[0]}"' for d in dieren) + "};")
    r.append("    public static final double[][] DIER_PLEK = {" + ", ".join(f"{{{d[1]:.2f}, {d[2]}, {d[3]:.2f}}}" for d in dieren) + "};")
    r.append("    public static final float[] DIER_YAW = {" + ", ".join(f"{d[4]:.1f}f" for d in dieren) + "};")
    hx, hz, hs, ha = HOK
    hy = L.grond(hx, hz)[1]
    r.append("    /** The Kippenhof's GsKip pen: middle x, y (feet), z, half size, number of chickens. */")
    r.append(f"    public static final int[] HOK = {{{hx}, {hy}, {hz}, {hs}, {ha}}};")
    rs = L.grond(*RESPAWN)
    r.append("    /** The respawn tile (feet) in the inner courtyard of the Hertogsburcht, and the yaw to face. */")
    r.append(f"    public static final int[] RESPAWN = {{{rs[0]}, {rs[1]}, {rs[2]}}};")
    r.append(f"    public static final float RESPAWN_YAW = {RESPAWN_YAW}f;")
    r.append("    /** Key blocks for the checks: x, y, z and the block id that must be there. */")
    r.append("    public static final int[][] SLEUTEL_PLEK = {" + ", ".join(f"{{{s[0]}, {s[1]}, {s[2]}}}" for s in sleutels) + "};")
    r.append("    public static final String[] SLEUTEL_BLOK = {" + ", ".join(f'"{s[3]}"' for s in sleutels) + "};")
    r.append("    /** Tiles that must be reachable on foot from the respawn tile: the two roads out (x, y, z). */")
    uit = [L.grond(*p) for p in UITGANGEN.values()]
    r.append("    public static final int[][] UITGANG = {" + ", ".join(f"{{{u[0]}, {u[1]}, {u[2]}}}" for u in uit) + "};")
    r.append("")
    r.append("    private GsKnabbelstedeData() {")
    r.append("    }")
    r.append("}")
    os.makedirs(os.path.dirname(OUT_JAVA), exist_ok=True)
    # (long lines on purpose: one array per line)
    with open(OUT_JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(r) + "\n")


# ---------------------------------------------------------------------------------------------------------------------------
def main():
    alleen_check = "--check" in sys.argv
    S, pois = K.bouw()
    riet = suikerriet(S)
    print(f"sugar cane removed where it would pop off (no water beside its ground block): {riet} blocks")
    oren, mis = dakoortjes(S)
    print(f"scene: {len(S.pal)} block states, {len(S.bomen)} trees, {oren} dakoortjes ({len(mis)} without a roof: {mis[:5]})")
    L = Loop(S)
    trappen = stapjes(S, L)
    L = Loop(S)
    print(f"halve stapjes: {len(trappen)} stairs ({Counter(t[0] for t in trappen)})")
    print("settled (what the game would turn them into anyway): %d dirt paths under a block -> dirt, %d bare dirt tops -> grass" % bezink(S))
    L = Loop(S)
    rest = volle_stappen(S, L)
    print(f"full-block rises left on routes: {len(rest)}" + (f" e.g. {rest[:6]}" if rest else ""))

    # block ids
    guhs, mc = bekende_blokken()
    guhs.add("guhs:dakoortje")
    onbekend = sorted({kaal(b) for b in S.pal if kaal(b) not in guhs and kaal(b) not in mc})
    if not mc:
        print("WARNING: no 26.1.2 client jar found, vanilla ids not checked")
        onbekend = [b for b in onbekend if b.startswith("guhs:")]
    print("unknown block ids:", onbekend or "none")

    # walking
    start = L.grond(*RESPAWN)
    assert start is not None, "respawn tile not standable"
    bereikt = L.bereik(start)
    print(f"walk: {len(bereikt)} tiles reachable from the respawn tile {start}")
    fout = 0
    npcs = []
    for (nid, x, z, yaw, waar) in NPCS:
        t = L.grond(x, z)
        ok = t is not None and t in bereikt
        if not ok:
            fout += 1
        print(f"  {'ok ' if ok else 'NOT'} {nid:18s} {t} ({waar})")
        if t is not None:
            npcs.append((nid, t[0], t[1], t[2], yaw))
    for naam, (x, z) in UITGANGEN.items():
        t = L.grond(x, z)
        ok = t is not None and t in bereikt
        fout += 0 if ok else 1
        print(f"  {'ok ' if ok else 'NOT'} uitgang {naam} {t}")
    hx, hz, _, _ = HOK
    ok = L.grond(hx, hz) in bereikt
    fout += 0 if ok else 1
    print(f"  {'ok ' if ok else 'NOT'} kippenhof {L.grond(hx, hz)}")

    # trees: trunk position free in the volume (the mod builds them)
    bomen = []
    for (soort, x, y, z) in S.bomen:
        bomen.append((soort, x, y, z))
        # the mod builds the trunk here: no flower or grass tuft in the trunk's column (else a log replaces a piece's plant)
        for yy in range(y, min(S.v.shape[1], y + 7)):
            if kaal(S.get(x, yy, z)).split(":")[1] in GEEN:
                S.set(x, yy, z, "minecraft:air")
    dieren = []
    for (soort, x, y, z, rot, kw) in S.fig:
        if soort in ("koe", "schaap"):
            mc_yaw = (180.0 - rot) % 360.0     # (render yaw 0 = head north; MC yaw 0 = south)
            dieren.append(("schaap_roze" if kw.get("roze") else soort, x, int(y), z, mc_yaw))
    # key blocks: the well water, the drawbridge, the hall door, the church bell, a dakoortje, the mill wheel axle
    sleutels = []
    for (x, y, z) in ((84, G, 78), (114, G, 60), (114, G + 2, 45), (54, G + 13, 93), (37, K.WAT + 1, 68)):
        sleutels.append((x, y, z, kaal(S.get(x, y, z))))
    for (x, y, z) in zip(*[a.tolist() for a in (S.v == S.idx.get("guhs:dakoortje[facing=south,kleur=lila]", -1)).nonzero()]):
        sleutels.append((x, y, z, "guhs:dakoortje"))
        break
    print("key blocks:", sleutels)
    if onbekend or fout:
        print(f"CHECK FAILED: {len(onbekend)} unknown ids, {fout} unreachable")
        if not alleen_check:
            sys.exit(1)
    if alleen_check:
        return

    stukken = []
    totaal = 0
    for i in range(K.N // STUK):
        for j in range(K.N // STUK):
            naam = f"stuk_{i}_{j}"
            n, p = schrijf_stuk(S, i * STUK, j * STUK, os.path.join(OUT_NBT, naam + ".nbt"))
            totaal += n
            stukken.append((naam, i * STUK, j * STUK))
            print(f"wrote {naam}.nbt: {n} cells, {p} states")
    schrijf_java(S, L, stukken, bomen, npcs, dieren, sleutels)
    print(f"wrote {os.path.relpath(OUT_JAVA, ROOT)}: {len(bomen)} trees, {len(npcs)} NPCs, {len(dieren)} animals; {totaal} cells in all")


if __name__ == "__main__":
    main()
