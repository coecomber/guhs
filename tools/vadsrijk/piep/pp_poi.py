"""Het Piep Paradijs: every named spot (pp_*). Writes feature/vadsrijk/piep/wereld/PpPlekken.java and guhs_vw_tools/PIEP_IDS.md.

Two kinds: STAND spots (a player / NPC can stand there: solid below, 2 air blocks, reachable on foot from the entrances; checked by
pp_check.py and PpWereldGameTests) and ANKERS (a point in water, air or a block: fishing water, sound sources, a mill's hub, ...).
y = the block the feet are in. Never rename an id after publishing.
"""
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HIER)
import pp_indeling as I  # noqa: E402
import pp_plan as PP  # noqa: E402

ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "piep", "wereld", "PpPlekken.java")
MD = os.path.abspath(os.path.join(ROOT, "..", "guhs_vw_tools", "PIEP_IDS.md"))
GROT_Y = 74


def plekken():
    """{id: (dx, dz, y or None (= the ground / path), text, soort)}  soort: plek / npc / picknick / ingang / geheim / anker"""
    u = {}

    def zet(pid, dx, dz, tekst, soort="plek", y=None):
        assert pid not in u, pid
        u[pid] = (dx, dz, y, tekst, soort)
    H = I.HUIZEN
    N = PP.niveau
    # ---- the contract's places
    zet("pp_muisjesplein", -150, -46, "Muisjesplein, south of the cheese fountain")
    x, z = I.deur(H["raadhuisje"], 2)
    zet("pp_raadhuisje", x, z, "in front of the Piep-raadhuisje (its steps)")
    x, z = I.deur(H["molen"], 1)
    zet("pp_molen", x, z, "door of the Muisjesmolen (cheese dairy)")
    zet("pp_kaasmarkt", -156, -52, "middle of the cheese market (4 stalls round the square)")
    zet("pp_theewijkje", -168, -146, "the little tea square, by the long tea table")
    zet("pp_theetuin", -236, -117, "SECRET: the tea garden behind the hedge", "geheim")
    zet("pp_wortelholletjes", -140, 112, "the Muisjesheuvels (root holes), on the path")
    x, z = I.deur(H["kraamkamer"], 2)
    zet("pp_kraamkamer", x, z, "in front of the Kraamkamer (door south, play meadow behind you)")
    zet("pp_wensboom", 0, 7, "under the Wensboom (the round bench)")
    zet("pp_blub_oever", 95, -26, "the Blub shore, between the bubble domes")
    zet("pp_zangkom", 136, -20, "Zangkom: the floor in front of the stage (aisle to the west)")
    x, z = I.deur(H["badhuis"], 2)
    zet("pp_badhuis", x, z, "the bubble bathhouse (north side)")
    zet("pp_vakantiehoekje", 130, 118, "holiday corner, between the hammocks")
    zet("pp_boomgaard", 112, -162, "blossom orchard, on the path")
    zet("pp_paddenstoelen", -54, -192, "giant mushroom grove, on the path")
    zet("pp_bloemenvelden", -26, 206, "the colour-block flower fields, on the side path")
    zet("pp_wolkenweide", 206, 108, "Wolkenweide (quiet east side)")
    zet("pp_plonsjesrots", -30, 34, "Plonsje's rock in the lake (stepping stones)")
    zet("pp_bellendraaknest", -30, -209, "SECRET: the bellendraak nest (kaasknabbel heap)", "geheim")
    fx, fz, ux, uz, bw = PP._waterval_geo("sluierval")       # the secret cave: in the buttress behind the fall
    zet("pp_sluierval_grotje", round(fx + ux * 7) - I.CX, round(fz + uz * 7) - I.CZ, "SECRET: the little cave behind De Sluierval", "geheim",
        GROT_Y)
    for (pid, dx, dz), naam in zip(I.PICKNICK, I.PICKNICK_NAAM):
        zet(pid, dx, dz + 2, f"picnic blanket '{naam}' (rest + travel spot; stand 2 south of the blanket)", "picknick")
    for pid, (dx, dz) in I.INGANGEN.items():
        zet(pid, dx, dz, "just inside the entrance: " + {"pp_ingang_west": "west tunnel", "pp_ingang_zuid": "south tunnel",
                                                          "pp_ingang_noordoost": "mountain pass"}[pid], "ingang")
    # ---- NPC standing spots
    zet("pp_npc_burgemuis", -147, -70, "Burgemuis Kaasje, on the steps of the Piep-raadhuisje", "npc")
    zet("pp_npc_raad_binnen", -150, -79, "inside the Piep-raadhuisje (desk)", "npc", N("raadhuisje") + 1)
    x, z = I.deur(H["theepot_1"], 2)
    zet("pp_npc_oma_piep", x + 2, z, "Oma Piep, beside the door of the pink teapot", "npc")
    zet("pp_npc_oma_binnen", H["theepot_1"]["dx"], H["theepot_1"]["dz"], "inside Oma Piep's teapot", "npc", N("theepot_1"))
    x, z = I.deur(H["molen"], 2)
    zet("pp_npc_molenaar", x - 3, z, "the cheese miller, beside the mill's door", "npc")
    zet("pp_molen_binnen", H["molen"]["dx"], H["molen"]["dz"] - 2, "inside the mill, by the cheese vat (ambacht: making cheese)", "plek",
        N("molen"))
    for i, (dx, dz) in enumerate(I.KAASMARKT):
        ux_ = 1 if dx < I.PLEIN[0] else -1
        zet(f"pp_npc_kaaskraam_{i + 1}", dx - 2 * ux_, dz, f"behind cheese stall {i + 1}", "npc")
    for i in range(2, 7):
        x, z = I.deur(H[f"theepot_{i}"], 1)
        zet(f"pp_npc_theepot_{i}", x, z, f"in front of teapot house {i}", "npc")
    for i in range(1, 6):
        x, z = I.deur(H[f"kopje_{i}"], 1)
        zet(f"pp_npc_kopje_{i}", x, z, f"in front of teacup house {i}", "npc")
    for i in range(1, 10):
        x, z = I.deur(H[f"wortel_{i}"], 1)
        zet(f"pp_npc_wortel_{i}", x, z, f"in front of root hole {i}" + (" (tea quarter)" if i <= 3 else " (Muisjesheuvels)"), "npc")
    zet("pp_npc_kraamzuster", -42, 139, "the nursery guh, beside the Kraamkamer's door", "npc")
    zet("pp_kraamkamer_binnen", -38, 128, "inside the Kraamkamer (the cribs)", "plek", N("kraamkamer"))
    zet("pp_kraamkamer_speelweide", -38, 146, "the Kraamkamer's play meadow")
    for i in range(1, 6):
        h = H[f"bubbelkoepel_{i}"]
        x, z = I.deur(h, 1)
        zet(f"pp_npc_bubbelkoepel_{i}", x, z, f"in front of bubble dome {i}", "npc")
        zet(f"pp_bubbelkoepel_{i}_binnen", h["dx"], h["dz"], f"inside bubble dome {i}", "plek", N(f"bubbelkoepel_{i}"))
    for i in range(1, 4):
        x, z = I.deur(H[f"schelp_{i}"], 1)
        zet(f"pp_npc_schelp_{i}", x, z, f"in front of shell house {i}", "npc")
    zet("pp_npc_badmeester", 80, 60, "the bath attendant, beside the bubble bath", "npc")
    zet("pp_npc_dirigent", 133, -24, "the choir conductor, on the Zangkom floor beside the stage", "npc")
    zet("pp_npc_vakantie_1", 126, 130, "a holiday guh by the parasols", "npc")
    zet("pp_npc_vakantie_2", 136, 132, "another holiday guh", "npc")
    zet("pp_npc_boomgaard", 104, -158, "the orchard keeper", "npc")
    zet("pp_npc_paddenstoel", -60, -186, "a mouse under the giant mushrooms", "npc")
    zet("pp_npc_bloemen", -30, 172, "the flower-field mouse (north end of the fields)", "npc")
    zet("pp_npc_weide", 198, 104, "the cloud-sheep herder at the Wolkenweide", "npc")
    zet("pp_npc_wensboom", -7, 5, "a wisher at the Wensboom", "npc")
    zet("pp_npc_visser", 62, 22, "a fisher Blub on the pier", "npc")
    zet("pp_npc_ingang_west", -274, -14, "a welcoming mouse inside the west tunnel", "npc")
    zet("pp_npc_ingang_zuid", 6, 252, "a welcoming mouse inside the south tunnel", "npc")
    zet("pp_npc_ingang_noordoost", 124, -190, "a welcoming mouse at the foot of the pass", "npc")
    zet("pp_npc_rondje_1", -90, 4, "west side of the lake walk", "npc")
    zet("pp_npc_rondje_2", 10, 92, "south side of the lake walk", "npc")
    zet("pp_npc_rondje_3", 30, -94, "north side of the lake walk", "npc")
    # ---- quest / activity spots
    zet("pp_zangkom_podium", 144, -20, "Zangkom: on the stage", "plek", 67)
    for i, (dx, dz) in enumerate([(143, -24), (142, -22), (142, -18), (143, -16), (146, -20)]):
        zet(f"pp_koor_{i + 1}", dx, dz, f"choir spot {i + 1} on the stage", "npc", 67)
    zet("pp_zangkom_zitje_1", 130, -30, "a seat row (north-west)", "plek", 68)
    zet("pp_zangkom_zitje_2", 130, -10, "a seat row (south-west)", "plek", 68)
    zet("pp_hangmat_1", 115, 123, "beside hammock 1 (the hammock is 1 north of it)")
    zet("pp_hangmat_2", 143, 129, "beside hammock 2")
    zet("pp_badhuis_bad", 90, 61, "the rim of the bubble bath")
    for i, (dx, dz) in enumerate([(96, -150), (124, -152), (112, -134), (90, -166), (130, -140)]):
        zet(f"pp_fruit_{i + 1}", dx, dz, f"fruit tree {i + 1} in the orchard (stand next to the trunk)")
    for i, (dx, dz) in enumerate([(104, -150), (118, -172), (-28, 170)]):
        zet(f"pp_bijenkorf_{i + 1}", dx, dz, f"blossom beehive {i + 1} (stand in front of it, hive 1 north)")
    for i, (dx, dz) in enumerate([(-44, 170), (-60, 186), (-50, 200), (-76, 214), (-70, 226), (200, 120), (186, 92), (-96, 150)]):
        zet(f"pp_pluk_{i + 1}", dx, dz, f"flower picking spot {i + 1}")
    zet("pp_wezen_eenhoorn", -100, 200, "pluiseenhoorntjes: middle of their meadow (flower fields, west side)")
    zet("pp_wezen_bellendraak", -40, -206, "bellendraakjes: round the mushroom grove")
    zet("pp_wezen_glimfee", 4, 10, "glimfeetjes: the island (evenings)")
    zet("pp_wezen_wolkenschaap", 216, 118, "cloud sheep + deer: the Wolkenweide")
    zet("pp_wezen_konijn", -120, 120, "bunnies: the Muisjesheuvels")
    zet("pp_theekopjeseiland", -34, -25, "the giant teacup on its island (stepping stones)")
    zet("pp_lelie_eilandje", 36, 14, "the lily island (bridge + pier)")
    # ---- anchors (not stand spots)
    for i, (dx, dz) in enumerate([(62, 30), (44, 24), (-60, 20), (-4, 58), (30, -58), (-52, -20)]):
        zet(f"pp_anker_vis_{i + 1}", dx, dz, f"fishing water {i + 1} (lake surface, still water; shore / pier within 12)", "anker", 62)
    zet("pp_anker_plonsje", -46, 30, "Plonsje's water (lake, deep)", "anker", 62)
    for naam, *_ in I.WATERVALLEN:
        fx, fz, ux, uz, bw = PP._waterval_geo(naam)
        zet(f"pp_anker_{naam}", round(fx - ux * 2) - I.CX, round(fz - uz * 2) - I.CZ, f"the foot of the waterfall {naam} (sound, mist)",
            "anker", 74)
    fx, fz, ux, uz, bw = PP._waterval_geo("sluierval")
    zet("pp_anker_regenboog", round(fx - ux * 10) - I.CX, round(fz - uz * 10) - I.CZ,
        "middle of the rainbow's foot line in front of De Sluierval (arc radius 48, plane = east-west)", "anker", 74)
    for i, (dx, dz, beek) in enumerate(I.MOLENTJES):
        zet(f"pp_anker_molentje_{i + 1}", dx, dz, f"little mill {i + 1} at the {beek} (sound)", "anker", PP.grond(*I.P(dx, dz)) + 10)
    zet("pp_anker_molen", I.MOLEN[0], I.MOLEN[1], "the Muisjesmolen's cap (sails turn, sound)", "anker", N("molen") + 16)
    zet("pp_anker_kaasketel", I.MOLEN[0], I.MOLEN[1] + 2, "the cheese vat inside the mill", "anker", N("molen"))
    for i, (dx, dz) in enumerate([(-20, -205), (-16, -140), (140, -170), (72, -102), (206, 32), (122, 34), (-150, 176), (-90, 102),
                                  (-244, -74), (-220, -30), (-140, -12)]):
        zet(f"pp_anker_beek_{i + 1}", dx, dz, f"brook sound {i + 1}", "anker", PP.grond(*I.P(dx, dz)))
    for i, (dx, dz) in enumerate(I.WATERLELIEHUISJES):
        zet(f"pp_waterlelie_{i + 1}", dx, dz, f"inside water-lily house {i + 1} on the lake (lily pads lead to it)", "plek", 63)
    return u


def wereld():
    uit = {}
    for pid, (dx, dz, y, tekst, soort) in plekken().items():
        x, z = I.P(int(round(dx)), int(round(dz)))
        uit[pid] = (x, y if y is not None else PP.loop(x, z), z, tekst, soort)
    return uit


def schrijf_md(alle, klaar):
    L = ["# PIEP_IDS: Het Piep Paradijs, every named spot (slice wereld, branch 116-piep-wereld)", "",
         "Ids are FINAL (never renamed). Coordinates are block positions, y = the block the feet are in. Java: "
         "`nl.juiced.guhs.feature.vadsrijk.piep.wereld.PpPlekken` (`plek(id)` -> BlockPos or null, `ALLE`, `PICKNICK`, `INGANGEN`, "
         "`GEHEIMEN`, `ANKERS`).",
         "Look ids up by name at runtime, null-safe (no compile dependency).",
         ("**State: built and checked in the real tiles.**" if klaar else
          "**State: planned from the ground plan; x/z may still move a few blocks and y by 1-2 while building. Re-read before your final commit.**"),
         "", "Stand spots = solid below, 2 air blocks, reachable on foot. `pp_anker_*` = a point in water / air / a block.", ""]
    for soort, kop in (("ingang", "Entrances (just inside)"), ("plek", "Places, activities"), ("geheim", "Secrets"), ("picknick", "Picnic blankets"),
                       ("npc", "NPC standing spots"), ("anker", "Anchors (no stand spots)")):
        L += [f"## {kop}", "", "| id | x, y, z | what |", "|---|---|---|"]
        for pid, (x, y, z, t, s) in sorted(alle.items()):
            if s == soort:
                L.append(f"| `{pid}` | {x}, {y}, {z} | {t} |")
        L.append("")
    extra = os.path.join(HIER, "ids_extra.md")
    if os.path.exists(extra):
        L.append(open(extra, encoding="utf-8").read())
    open(MD, "w", encoding="utf-8", newline="\n").write("\n".join(L))


def schrijf_java(alle):
    def lijst(*soort):
        return ", ".join(f'"{k}"' for k in sorted(alle) if alle[k][4] in soort)
    regels = ",\n".join(f'            Map.entry("{k}", new BlockPos({v[0]}, {v[1]}, {v[2]}))' for k, v in sorted(alle.items()))
    src = f"""package nl.juiced.guhs.feature.vadsrijk.piep.wereld;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;

/**
 * GENERATED by tools/vadsrijk/piep/pp_poi.py (do not edit by hand; the same list is guhs_vw_tools/PIEP_IDS.md): every named spot of
 * Het Piep Paradijs (the basin inside the mountain ring, lake middle {I.CX}, {I.CZ}). Stand spots are checked against the real tiles
 * (tools/vadsrijk/piep/pp_check.py, PpWereldGameTests): solid below, two air blocks, reachable from the entrances.
 */
public final class PpPlekken {{
    /** The lake's middle (= the middle of the ring). */
    public static final int MIDDEN_X = {I.CX}, MIDDEN_Z = {I.CZ};

    public static final Map<String, BlockPos> ALLE = Map.ofEntries(
{regels});

    /** The picnic blankets (rest + travel spots), in order. */
    public static final List<String> PICKNICK = List.of({lijst("picknick")});
    /** The entrances, just inside. */
    public static final List<String> INGANGEN = List.of({lijst("ingang")});
    /** The secrets. */
    public static final List<String> GEHEIMEN = List.of({lijst("geheim")});
    /** Points that are no stand spots (fishing water, sounds, hubs). */
    public static final List<String> ANKERS = List.of({lijst("anker")});

    private PpPlekken() {{
    }}

    /** The spot with this id, or null. */
    @Nullable
    public static BlockPos plek(String id) {{
        return ALLE.get(id);
    }}
}}
"""
    os.makedirs(os.path.dirname(JAVA), exist_ok=True)
    open(JAVA, "w", encoding="utf-8", newline="\n").write(src)


if __name__ == "__main__":
    a = wereld()
    schrijf_md(a, "--klaar" in sys.argv)
    schrijf_java(a)
    print(len(a), "plekken ->", MD)
