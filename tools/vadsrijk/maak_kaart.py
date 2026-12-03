"""Builds the whole Vadsrijk zone-1 map as 64x320x64 structure tiles (CONTRACT_VADSRIJK §10).

Run from the project root:  python tools/vadsrijk/maak_kaart.py [--alleen tx,tz ...] [--geen-cache] [--kaartbeeld]
Output: src/main/resources/data/guhs/structure/vadsrijk/tegels/t_<tx>_<tz>.nbt, tools/vadsrijk/_cache/kaart_bovenaanzicht.png,
tools/vadsrijk/_cache/plekken.json (all POIs, mirrored in WereldPlekken.java / POI_VADSRIJK.md).
  U-GROOTTE: afterwards kaartpak.py packs all tiles into build/generated/kaartpak/data/guhs/vadsrijk/kaart.gpak (what the jar ships;
  gradlew kaartPak does the same before every build) and verifies them tile by tile.
Pipeline:
  1. kamp/kamp_wereld.py and stad/stad_wereld.py build Knuffelkamp and Zwamzoet (render generators) -> _cache/*.npz
     (separate processes: the two kit folders share module names);
  2. wereld/kaart.py: the 2D plan (heights, areas, paths, scars, Kloof, sea);
  3. wereld/bouwsels.py: the hand-made set pieces (Zwamtempel + dungeon, De Haven, arena, slime hill, needles, fossil
     bridge, turtle island, stal, caves + crystal chamber, giant mushrooms, campfires, decoration);
  4. wereld/tegels.py: terrain columns + stamps + points -> hollowed -> nbt.
"""
import argparse
import json
import os
import subprocess
import sys
import time

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HIER, "wereld"))
sys.path.insert(0, os.path.join(HIER, "stad"))
CACHE = os.path.join(HIER, "_cache")
ROOT = os.path.abspath(os.path.join(HIER, "..", ".."))
UIT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")

import kaart as KA  # noqa: E402
import tegels as TG  # noqa: E402


def scene(naam, map_, script, opnieuw):
    npz = os.path.join(CACHE, naam + ".npz")
    if opnieuw or not os.path.exists(npz):
        t = time.time()
        subprocess.run([sys.executable, script, npz], cwd=os.path.join(HIER, map_), check=True)
        print(f"  {naam}: {time.time() - t:.0f} s")
    d = np.load(npz)
    with open(npz.replace(".npz", ".json"), encoding="utf-8") as f:
        info = json.load(f)
    return TG.Stempel(naam, d["v"], [str(s) for s in d["pal"]], d["off"]), info, d


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--alleen", default=None, help="tx,tz;tx,tz;...")
    ap.add_argument("--geen-cache", action="store_true")
    ap.add_argument("--zonder-bouwsels", action="store_true")
    ap.add_argument("--audit", action="store_true", help="afterwards: walkability audit (AUDIT_VADSRIJK.md) + the safe spots json for "
                    "the unstuck key (tools/vadsrijk/audit/audit.py, ~80 s)")
    ap.add_argument("--zone", default="alle", choices=("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "vasteland", "alle"))   # zone 7: Vadswatt, zone 8: Het Ridderrijk   # [zone 2] [zone 3] [T-Z4WERELD] [T-Z5WERELD] [U-Z6WERELD] which zone(s) to build
    ap.add_argument("--werkers", type=int, default=6)   # [zone 3] parallel tile workers for zone 3
    ap.add_argument("--geen-pak", action="store_true", help="U-GROOTTE: skip packing + verifying the tiles into kaart.gpak "
                    "(gradlew kaartPak does it anyway before every build)")
    a = ap.parse_args()
    _t_verbind = time.time()                    # U-HEKKEN: every tile written from now on gets the connection pass
    os.environ["GUHS_VERBIND_LATER"] = "1"      # U-HEKKEN: the zone makers leave the pass to us (verbind.py)
    try:
        _main(a)
    finally:
        os.environ.pop("GUHS_VERBIND_LATER", None)
    sys.path.insert(0, HIER)
    import overgang                             # U-OVERGANG: zone edges onto the shared open sea (floor, floor block, clouds)
    overgang.main()
    if a.zone in ("6", "7", "vasteland", "alle") and not a.alleen:   # 1.11 continent: zone 6 + 7 outer rings into the mainland
        subprocess.run([sys.executable, os.path.join(HIER, "vasteland", "meng_vl.py")], cwd=ROOT, check=True)
    sys.path.insert(0, os.path.join(HIER, "stadsleven"))   # U-LEVEN-STAD: a pink playground in every hub town (before the
    import speeltuin                                         # connection pass: its fences come out connected)
    os.environ["GUHS_VERBIND_LATER"] = "1"                   # (the pass below covers its tiles)
    speeltuin.main([])
    import terugportalen                                     # 1.10.3: a central return portal in every safe town (same spots as
    terugportalen.main([])                                   # data/guhs/vadsrijk/terugportalen.txt + the live patches)
    if a.zone in ("1", "alle"):                              # 1.10.4: the Ambachtseiland + the Knuffelkamp path (own process: the
        subprocess.run([sys.executable, os.path.join(HIER, "kamp", "ambacht_kaart.py")], cwd=ROOT, check=True)   # kamp kit's modules)
    os.environ.pop("GUHS_VERBIND_LATER", None)
    import verbind                              # U-HEKKEN: fences/walls/panes/chains/garlands connected (+ tile borders)
    verbind.na_sinds(_t_verbind)
    import vrijpad                              # W-BEREIK: lanterns/chains/floating rails out of the walking lines (all zones)
    vrijpad.na_sinds(_t_verbind)
    verbind.na_sinds(_t_verbind)                # W-INT: vrijpad took pieces out of lines: connect the states again (stable:
                                                # vrijpad keeps the railing corners the pass fills)
    import stapjes                              # 1.11 STAPJES: half steps (stairs/slabs) on every 1-block rise of a built walking
    stapjes.na_sinds(_t_verbind)                # route (LEESMIJ_BOUWREGELS §3); runs the connection pass again on the tiles it changes
    if a.audit and not a.alleen and a.zone in ("1", "alle"):   # (was at the end of zone 1, before the pass)
        subprocess.run([sys.executable, os.path.join(HIER, "audit", "audit.py")], cwd=ROOT, check=True)
    if a.audit and not a.alleen:                # U-HEKKEN: the connection check (AUDIT_VERBIND.md), must be ~0
        subprocess.run([sys.executable, os.path.join(HIER, "audit", "verbindcheck.py")], cwd=ROOT, check=True)
    if a.audit and not a.alleen:                # W-BEREIK: the global survival reachability check (BEREIK_RAPPORT.md)
        subprocess.run([sys.executable, os.path.join(HIER, "bereikcheck.py")], cwd=ROOT, check=True)
    if not a.geen_pak:                          # U-GROOTTE: the compact map pack the jar ships (data/guhs/vadsrijk/kaart.gpak)
        subprocess.run([sys.executable, os.path.join(HIER, "kaartpak.py")], cwd=ROOT, check=True)


def _main(a):
    if a.zone == "2":   # [zone 2] only the zone-2 map (tools/vadsrijk/zone2)
        return zone2(a)
    if a.zone == "3":   # [zone 3] only the zone-3 map (tools/vadsrijk/zone3)
        return zone3(a)
    if a.zone == "4":   # [T-Z4WERELD] only the zone-4 map (tools/vadsrijk/zone4)
        return zone4(a)
    if a.zone == "5":   # T-Z5WERELD: only the zone-5 map (tools/vadsrijk/zone5, Hoogvads on Moeder Wolkwal; build zone 4 first)
        return zone5(a)
    if a.zone == "6":   # U-Z6WERELD: only the zone-6 map (tools/vadsrijk/zone6, Het Zijdeland)
        return zone6(a)
    if a.zone == "7":   # zone 7: only the Vadswatt map (tools/vadsrijk/zone7)
        return zone7(a)
    if a.zone == "8":   # zone 8: only the Ridderrijk map (tools/vadsrijk/zone8)
        return zone8(a)
    if a.zone == "9":   # zone 9: only Het Opengeslagen Boek (tools/vadsrijk/zone9)
        return zone9(a)
    if a.zone == "10":   # zone 10 + 11: De Holle Berg and Het Keizerrijk, the land (tools/vadsrijk/zone10)
        return zone10(a)
    if a.zone == "vasteland":   # 1.11: the placeholder mainland around zone 6/7 (tools/vadsrijk/vasteland; zone 7 first)
        return vasteland(a)
    os.makedirs(CACHE, exist_ok=True)
    os.makedirs(UIT, exist_ok=True)
    t0 = time.time()
    kamp, kamp_poi, kamp_d = scene("kamp", "kamp", "kamp_wereld.py", a.geen_cache)
    stad, stad_info, _ = scene("stad", "stad", "stad_wereld.py", a.geen_cache)
    tempel = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "wereld", "portaaltempel.nbt")
    if a.geen_cache or not os.path.exists(tempel):
        os.makedirs(os.path.dirname(tempel), exist_ok=True)
        subprocess.run([sys.executable, "portaaltempel_wereld.py", tempel], cwd=os.path.join(HIER, "kamp"), check=True)
    print(f"scenes klaar ({time.time() - t0:.0f} s)")
    K = KA.Kaart()
    print(f"kaart klaar ({time.time() - t0:.0f} s)")
    import fundering1                                      # X-Z1GROND: the real ground heights (+ paths) for the foundation
    T_grond, pad_grond = fundering1.grond(K), fundering1.paden(K)   # pass and the height-based funderingcheck of zone 1
    fundering1.schrijf_cache(T_grond, pad_grond)
    W = TG.Wereld(K)
    W.stempel(kamp)
    W.stempel(stad)
    plekken = {"kamp": kamp_poi, "stad": stad_info, "ambacht": ambacht_plekken()}
    if not a.zonder_bouwsels:
        import bouwsels
        plekken.update(bouwsels.bouw_alles(W, K, kamp_d))
        bouwsels.kamp_arena(plekken["wereld"], kamp_poi)
        bouwsels.lijn0_kampsteiger(W, plekken["wereld"], kamp_poi)   # W-SCHEPEN: line 0's camp tip
        for d in deuren(plekken).values():
            bouwsels.deurkopie(W, d)
        java_plekken(plekken)
    print(f"bouwsels klaar ({time.time() - t0:.0f} s), {len(W.stempels)} stempels")
    mis = __import__("blokken").controleer(W.palet)
    if mis:
        print("ONBEKENDE BLOKKEN:", mis)
    GROT = grot_module()                                   # U-GROTTEN: the zone-1 cave (Zwamgrot), states known before the lut
    for _s in GROT.staten(1):
        W.palet.id(_s)
    lut = W.opaak_lut()
    tegels = [(tx, tz) for tx in range(KA.TX0, KA.TX1 + 1) for tz in range(KA.TZ0, KA.TZ1 + 1)]
    if a.alleen:
        tegels = [tuple(int(v) for v in s.split(",")) for s in a.alleen.split(";")]
    totaal, grootte = 0, 0
    bovenaan = {}
    for n, (tx, tz) in enumerate(tegels):
        vol = W.tegel(tx, tz)
        GROT.pas_toe(vol, tx, tz, W.palet.id, W.palet.lijst, 1)   # U-GROTTEN
        vol = W.hol(vol, lut)
        pad = os.path.join(UIT, f"t_{tx}_{tz}.nbt")
        nb = W.schrijf(vol, pad, plekken_nbt(plekken, tx, tz))
        totaal += nb
        grootte += os.path.getsize(pad)
        # top view: highest block per column
        heeft = vol > 0
        hy = np.where(heeft.any(1), 319 - np.argmax(heeft[:, ::-1, :], axis=1), -1)
        hid = np.take_along_axis(vol, np.clip(hy, 0, 319)[:, None, :], axis=1)[:, 0, :]
        bovenaan[(tx, tz)] = (hy.astype(np.int16), hid)
        if n % 40 == 0:
            print(f"  tegel {n}/{len(tegels)} ({tx},{tz}): {nb} blokken; totaal {grootte / 1e6:.1f} MB ({time.time() - t0:.0f} s)",
                  flush=True)
    print(f"{len(tegels)} tegels, {totaal} blokken, {grootte / 1e6:.1f} MB, palet {len(W.palet.lijst)} ({time.time() - t0:.0f} s)")
    fundering1.naloop(tegels, T_grond, pad_grond, KA.X0, KA.Z0)   # X-Z1GROND: walls/stems/logs down to the ground, poles/lamps
                                                                   # attached, floating plants away, pond rims closed
    with open(os.path.join(CACHE, "plekken.json"), "w", encoding="utf-8") as f:
        json.dump(plekken, f, indent=1)
    if not a.alleen:
        import kaartbeeld
        kaartbeeld.teken(W, bovenaan, os.path.join(CACHE, "kaart_bovenaanzicht.png"))
        sys.path.insert(0, HIER)
        import barriere      # T-WERELD: the Splinterwand tile row between the zone-1 and zone-2 grids (tz -12)
        barriere.maak_tegels()
    # hook (fix round 1, veilig): integration runs this once after the final regen, so the safe spots follow the map
    # U-HEKKEN: the walkability audit moved to main(), after the connection pass (the pass may raise a fence post)
    if a.zone == "alle":   # [zone 2] then the zone-2 map
        zone2(a)
        zone3(a)          # [zone 3] and the zone-3 map
        zone4(a)          # [T-Z4WERELD] and the zone-4 map
        zone5(a)          # T-Z5WERELD: and zone 5 LAST (its tiles tx 38..39 keep zone 4's blocks below y 118)
        zone6(a)          # U-Z6WERELD: Het Zijdeland (own tiles tx 51..66, no overlap)
        zone7(a)          # zone 7: Vadswatt (own tiles tx 55..69, tz -39..-26)
        zone8(a)          # zone 8: Het Ridderrijk (own tiles tx 71..90, tz -13..1; starts from the mainland's ground)
        zone9(a)          # zone 9: Het Opengeslagen Boek (own tiles tx 87..98, tz -26..-14; also starts from the mainland's ground)
        zone10(a)         # zone 10 + 11: De Holle Berg + Het Keizerrijk (tiles in indeling z10, z11, z11_noord; starts from the committed land)
        vasteland(a)      # 1.11: Het Grote Vasteland (every tile outside the zone boxes; eases onto zone 7's real edges)


def zone2(a):   # [zone 2] De Splinterpieken: own grid (local), written at world tiles tx 6..15, tz -23..-13 (T-WERELD), POI_Z2.md, Z2WereldPlekken.java
    sys.path.insert(0, os.path.join(HIER, "zone2"))
    import maak2
    maak2.maak(a.alleen)


def zone3(a):   # [zone 3] De Schemerwortel: own process (its render kit shares module names), tiles tx 29..42, tz -7..6 (revamp)
    cmd = [sys.executable, os.path.join(HIER, "zone3", "maak3.py"), "--werkers", str(a.werkers)]
    if a.alleen:
        cmd += ["--alleen", a.alleen]
    subprocess.run(cmd, cwd=ROOT, check=True)


def zone4(a):   # [T-Z4WERELD] De Lampionkust: own process (its render kit shares module names), tiles tx 27..39, tz -12..-5
    cmd = [sys.executable, os.path.join(HIER, "zone4", "maak4.py"), "--werkers", str(min(a.werkers, 5))]
    if a.alleen:
        cmd += ["--alleen", a.alleen]
    subprocess.run(cmd, cwd=ROOT, check=True)


def zone5(a):   # T-Z5WERELD: Hoogvads: own process (its render kit shares module names), tiles tx 38..48, tz -12..-5 (shared with zone 4)
    cmd = [sys.executable, os.path.join(HIER, "zone5", "maak5.py")]
    if a.alleen:
        cmd += ["--alleen", a.alleen]
    subprocess.run(cmd, cwd=ROOT, check=True)


def grot_module():
    """U-GROTTEN: the cave engine (tools/vadsrijk/grotten): one hand-made cave per zone, applied to the tiles before hollowing."""
    sys.path.insert(0, os.path.join(HIER, "grotten"))
    import grot
    return grot


def zone6(a):   # U-Z6WERELD: Het Zijdeland: own process (its render kit shares module names), tiles tx 51..66, tz -18..-7
    cmd = [sys.executable, os.path.join(HIER, "zone6", "maak6.py")]
    if a.alleen:
        cmd += ["--alleen", a.alleen]
    subprocess.run(cmd, cwd=ROOT, check=True)


def zone7(a):   # zone 7: Vadswatt: own process (its kit shares module names), tiles tx 55..69, tz -39..-26 (continent layout)
    cmd = [sys.executable, os.path.join(HIER, "zone7", "maak7.py")]
    if a.alleen:
        cmd += ["--alleen", a.alleen]
    subprocess.run(cmd, cwd=ROOT, check=True)


def zone8(a):   # zone 8: Het Ridderrijk: own process (one big window, ~2 GB), tiles tx 71..90, tz -13..1
    subprocess.run([sys.executable, os.path.join(HIER, "zone8", "maak8.py")], cwd=ROOT, check=True)


def zone10(a):   # zone 10 + 11: the land (zone10/maak10.py; ~5 min, ~2 GB): plan from the committed tiles, mountain, halls, Keizerrijk ground
    for s in ("maak10.py", "plekken10.py"):
        subprocess.run([sys.executable, os.path.join(HIER, "zone10", s)], cwd=ROOT, check=True)
    subprocess.run([sys.executable, os.path.join(HIER, "stadsleven", "terugportalen.py"), "--stad", "zone10_onderdak"], cwd=ROOT, check=True)


def zone9(a):   # zone 9: Het Opengeslagen Boek: own process (~1 GB), tiles tx 87..98, tz -26..-14
    subprocess.run([sys.executable, os.path.join(HIER, "zone9", "maak9.py")], cwd=ROOT, check=True)


def vasteland(a):   # 1.11: Het Grote Vasteland (tools/vadsrijk/vasteland/maak_vl.py; zone 6's blend runs after overgang in main())
    cmd = [sys.executable, os.path.join(HIER, "vasteland", "maak_vl.py")]
    if a.alleen:
        cmd += ["--alleen", a.alleen]
    subprocess.run(cmd, cwd=ROOT, check=True)


AMBACHT_PLEKKEN = os.path.join(HIER, "kamp", "ambacht_plekken.json")


def ambacht_plekken():
    """1.10.4: the Ambachtseiland POIs (written by kamp/ambacht_kaart.py, committed)."""
    if not os.path.exists(AMBACHT_PLEKKEN):
        return {}
    with open(AMBACHT_PLEKKEN, encoding="utf-8") as f:
        return json.load(f)


def plekken_nbt(plekken, tx, tz):
    return None


def deuren(plekken):
    d = {"ordetempel": plekken["stad"]["deuren"]["ordetempel"]}
    d["zwamtempel"] = plekken["wereld"]["deur_zwamtempel"]
    return d


def plat(prefix, o, uit):
    """All [x,y,z] points in the plekken tree as flat ids (kamp.x, stad.poi.x -> x, wereld.x -> x)."""
    if isinstance(o, list) and len(o) == 3 and all(isinstance(v, int) for v in o):
        uit[prefix] = o
    elif isinstance(o, dict):
        for k, v in o.items():
            plat(f"{prefix}.{k}" if prefix else k, v, uit)
    elif isinstance(o, list):
        for i, v in enumerate(o):
            plat(f"{prefix}.{i + 1}", v, uit)


JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "wereld", "WereldPlekken.java")


def java_plekken(plekken):
    alle = {}
    plat("", {"kamp": plekken["kamp"], "stad": plekken["stad"]["poi"], "gebouw": plekken["stad"]["gebouwen"],
              "wereld": plekken["wereld"], "ambacht": plekken.get("ambacht") or ambacht_plekken()}, alle)
    kort = {}
    for k, v in alle.items():
        for pre in ("kamp.", "stad.", "wereld.", "ambacht."):
            if k.startswith(pre):
                k = k[len(pre):]
        kort[k] = v

    def bp(v):
        return f"new BlockPos({v[0]}, {v[1]}, {v[2]})"
    W_ = plekken["wereld"]
    regels = []
    for id_, d in deuren(plekken).items():
        regels.append(f'            new Deur("{id_}", {bp(d["min"])}, {bp(d["max"])}, {bp(d["voor"])}, {d["kopie_y"]}, {str(d.get("as_", "x") == "x").lower()})')
    W_ = dict(W_)
    W_.update({k: v for k, v in plekken["stad"]["poi"].items() if k.startswith("uitkijk_")})   # U-OVERGANG: Zwamzoet's Reuzenhoed
    uit = [k for k in W_ if k.startswith("uitkijk_")]
    kv = [k for k in kort if "kampvuur" in k and not k.endswith(("_trap",))]
    src = f"""package nl.juiced.guhs.feature.vadsrijk.wereld;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;

/**
 * GENERATED by tools/vadsrijk/maak_kaart.py from the map generator (do not edit by hand; the same list is POI_VADSRIJK.md).
 * Every position in zone 1 of Het Vadsrijk: campfires, arenas, NPC spots, shops, doors, secrets. {{@link #plek}} gives any of
 * them by id (the ids of {{@link #ALLE}}; {{@code /guhs vadsrijk wereld plek <id>}} teleports there).
 */
public final class WereldPlekken {{
    public static final int TEGEL_X0 = {KA.TX0}, TEGEL_X1 = {KA.TX1}, TEGEL_Z0 = {KA.TZ0}, TEGEL_Z1 = {KA.TZ1};
    /** First arrival (kern Gebieden.AANKOMST): the low jetty on the south coast of Knuffelkamp. */
    public static final BlockPos AANKOMST = {bp(W_["aankomst"])};
    public static final BlockPos KAMP_LANDING = {bp(plekken["kamp"]["steiger_eind"])}, HAVEN_LANDING = {bp(W_["luchtschip_haven_landing"])};
    public static final BlockPos KAMP_BEL = {bp(plekken["kamp"]["luchtschip_bel"])}, HAVEN_BEL = {bp(W_["luchtschip_haven_bel"])};

    /** A moving temple door: the box of its blocks, where you stand in front of it, the y of its hidden copy, wings along x? */
    public record Deur(String id, BlockPos min, BlockPos max, BlockPos voor, int kopieY, boolean langsX) {{
    }}

    public record Uitkijk(String id, BlockPos top) {{
    }}

    public static final List<Deur> DEUREN = List.of(
{(","+chr(10)).join(regels)});

    public static final List<Uitkijk> UITKIJKEN = List.of(
{(","+chr(10)).join(f'            new Uitkijk("{k[8:]}", {bp(W_[k])})' for k in uit)});

    /** The light beams of the Sporenwoud (the client draws them). */
    public static final List<BlockPos> LICHTSTRALEN = List.of(
{(","+chr(10)).join("            " + bp(v) for v in W_["lichtstralen"])});

    public static final List<BlockPos> KAMPVUREN = List.of(
{(","+chr(10)).join("            " + bp(kort[k]) for k in sorted(kv))});

    public static final Map<String, BlockPos> ALLE = Map.ofEntries(
{(","+chr(10)).join(f'            Map.entry("{k}", {bp(v)})' for k, v in sorted(kort.items()))});

    private WereldPlekken() {{
    }}

    public static BlockPos plek(String id) {{
        return ALLE.get(id);
    }}
}}
"""
    with open(JAVA, "w", encoding="utf-8", newline=chr(10)) as f:
        f.write(src)
    with open(os.path.join(CACHE, "plekken_plat.json"), "w", encoding="utf-8") as f:
        json.dump(kort, f, indent=1)
    print("WereldPlekken.java:", len(kort), "plekken")
    poi_md(kort, plekken)


SECTIES = [
    ("Arrival, travel, ways home", ("aankomst", "steiger", "luchtschip", "terugportaal", "lift_")),
    ("Campfires (unlit `minecraft:campfire[lit=false]`, kern checkpoints) + ridder-guh spots", ("kampvuur", "ridder_")),
    ("Arenas (centre / straal / deur = stand outside the door / bord = respawn board)", ("arena_",)),
    ("Zwamtempel (dungeon)", ("deur_zwamtempel", "zwamtempel_", "puzzel", "geheim_tempelkamer")),
    ("Zwamzoet: ordetempel, plein, questbord, hats (cap tops)", ("ordetempel", "deur_ordetempel", "plein", "questbord", "guhpoort", "hoed_")),
    ("Zwamzoet buildings (deur = stand outside the door, binnen = interior centre, doos = bounding box)", ("gebouw.",)),
    ("Knuffelkamp", ("ordetent", "training", "tempeltje", "vijver", "vuurtoren")),
    ("Ambachtseiland (1.10.4, west of Knuffelkamp over its bridge; a hut: voor = yard stand spot, deur = door, binnen = inside; a gather "
     "zone: midden = stand spot, min/max = its box corners, npc = the gatherer's spot)", ("ambacht_",)),
    ("De Haven + Stal", ("haven_", "stal.")),
    ("Viewpoints (top platform, panorama on first visit)", ("uitkijk_",)),
    ("Mika-spion clues + secrets", ("mika_", "geheim_")),
    ("Landmarks", ("slaapheuvel", "fossielbrug", "schildpad", "kristalkamer", "grot_", "lichtstralen", "waterval")),
]


def poi_md(kort, plekken):
    gedaan = set()
    r = ["# POI_VADSRIJK - coordinates of zone 1 (wereld slice)", "",
         "**v1, GENERATED** by `tools/vadsrijk/maak_kaart.py` from the real map (do not edit by hand; requests go to "
         "`../POI_VERZOEKEN.md`). Java: `nl.juiced.guhs.feature.vadsrijk.wereld.WereldPlekken` (`WereldPlekken.plek(\"id\")`, ids below). "
         "Dev: `/guhs vadsrijk wereld plek <id>` teleports there.", "",
         "All positions are **stand positions** (the air block a player/NPC stands in) in `guhs:vadsrijk`, unless a key says "
         "otherwise (`doos` = bounding box corners, door `min/max` = the door's own blocks). Sea level 62; mainland ground ~64-70; "
         "Zwamzoet ground stand y 64; Knuffelkamp plateau stand y 87.", ""]
    for titel, pres in SECTIES:
        regels = [(k, v) for k, v in sorted(kort.items()) if k not in gedaan and any(k.startswith(p) for p in pres)]
        if not regels:
            continue
        r += [f"## {titel}", "", "| id | x, y, z |", "|---|---|"]
        for k, v in regels:
            r.append(f"| `{k}` | {v[0]}, {v[1]}, {v[2]} |")
            gedaan.add(k)
        r.append("")
    rest = [(k, v) for k, v in sorted(kort.items()) if k not in gedaan]
    if rest:
        r += ["## Other", "", "| id | x, y, z |", "|---|---|"] + [f"| `{k}` | {v[0]}, {v[1]}, {v[2]} |" for k, v in rest] + [""]
    r += VASTE_TEKST
    with open(os.path.join(ROOT, "POI_VADSRIJK.md"), "w", encoding="utf-8", newline=chr(10)) as f:
        f.write(chr(10).join(r))


VASTE_TEKST = open(os.path.join(HIER, "poi_vast.md"), encoding="utf-8").read().split(chr(10)) if os.path.exists(os.path.join(HIER, "poi_vast.md")) else []


if __name__ == "__main__":
    main()
