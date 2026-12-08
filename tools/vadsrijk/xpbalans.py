"""W-BALANS: xp balance per zone of Het Vadsrijk (zones 1-10).

Reads the quest data (src/main/resources/data/guhs/vadsrijk/npc/quests*.json) and models the rest from the Java formulas:
  * curve      kern/Levels.java          stap(l) = round(40 + 25 * l^1.6) up to lv 40, from there x2 per 16 levels (1.11.1 curve C)
               (generic level gates quests); every xp SOURCE pays by basis(l) = the plain curve (Levels.beloningXp)
  * brake      kern/Spelers.java         1.11.1: quests xpRem (+3 full, then -15 %/level, min 10 %), creatures/bosses/caves xpRemVijand
               (+2 full, then 70/45/25/15/8 %, 5 % from +8)
  * mobs z1    wezens/mob/*.java          ~16 + 3*lv
  * mobs z2    zone2/wezens/mob/*.java    ~34 + 4*lv
  * mobs z3-6  Z3Xp.mob / Z5Wezen.xp5 / Z6Wezen.xp   basis(lv)/55 * gewicht (gewicht ~1)
  * elite      3x a normal mob (kern)
  * bosses     z3-z6 0.35 * basis(lv) (Z3Xp.baas, Z5Baas, Z6Baas); z1/z2 fixed formulas
  * dungeon    grotkerker/GrotKerker + KerkerData: solo run = 3 + 4 pack mobs + 1 elite + GrotBaas
               (max(150, f*basis(baasLv)); 1.11.1: first run KERKER_BAAS_F, later runs KERKER_HERHAAL_F)
Bonuses (rested xp, food, guild bond, streak, party) are NOT counted: this is the plain solo baseline.

Simulation per zone (greedy, like a normal player): before each main quest do every side quest that is unlocked and whose level
is met; when a quest's level gate blocks, grind the zone's own mobs (counted as minutes); at the end grind to the TARGET (the level
the next zone needs). Every scenario enters a zone at max(own end level, the zone's entry gate).

Scenario D (1101-balans) = main quests + N dungeon runs, no side quests (table "Alleen hoofd + kerker-runs").

Usage:  python tools/vadsrijk/xpbalans.py [--kpm 2.0] [--onderweg 5] [--zone N] [--runs 3] [--schaal z:hoofd:zij]
"""
import argparse
import glob
import json
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", ".."))
QDIR = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "npc")
MAX = 100   # (1.11: Levels.MAX 70 -> 100)


KNIK, VERDUBBEL = 40, 16   # (1.11.1: Levels.KNIK / VERDUBBEL)


def basis(l):
    """The plain curve: what one level used to cost; the base of every xp reward (Levels.beloningXp)."""
    l = max(1, min(MAX - 1, l))
    return max(1, round(40 + 25 * l ** 1.6))


def stap(l):
    """The xp needed from level l to l + 1 (Levels.xpVoor): the plain curve, from lv 40 on doubling every 16 levels."""
    l = max(1, min(MAX - 1, l))
    x = 40 + 25 * min(l, KNIK) ** 1.6
    if l > KNIK:
        x *= 2 ** ((l - KNIK) / VERDUBBEL)
    return max(1, round(x))


TOT = [0, 0]
for _l in range(1, MAX + 1):
    TOT.append(TOT[-1] + stap(_l))


def totaal(level):
    return TOT[level]


def level_van(xp):
    l = 1
    while l < MAX and xp >= TOT[l + 1]:
        l += 1
    return l


def level_f(xp):
    """Level with a fraction (52.40 = 40 % into 52)."""
    l = level_van(xp)
    if l >= MAX:
        return float(MAX)
    return l + (xp - TOT[l]) / stap(l)


# ---- zones ---------------------------------------------------------------------------------------------------------------------
# file, entry gate (first main quest lv), target (the level the NEXT zone needs: its first main quest / band), mob areas
# (name, minLv, maxLv), dungeon (name, minLv, maxLv, eliteLv, baasLv), optional first boss kills (name, xp-function args)
ZONES = {
    1: dict(naam="Het Klodderdal", file="quests.json", doel=20, mob="z1",
            gebieden={"klodderweide": (1, 6), "sporenwoud": (6, 13), "druipgrotten": (12, 18), "zwamtempel": (18, 20)},
            kerker=("Zwamgrot", 11, 13, 13, 14)),
    2: dict(naam="De Splinterpieken", file="quests_z2.json", doel=30, mob="z2",
            gebieden={"z2_galmhellingen": (20, 25), "z2_knuffelmeer": (25, 30), "z2_splinterkloof": (30, 34), "z2_spiegelburcht": (33, 35)},
            kerker=("Kristalgrot", 22, 24, 24, 25)),
    3: dict(naam="De Schemerwortel", file="quests_z3.json", doel=50, mob="std",
            gebieden={"z3_kruinzee": (30, 34), "z3_takkenbanen": (34, 38), "z3_schorsstad": (40, 43), "z3_wortelvelden": (43, 46),
                      "z3_wortelduister": (46, 49)},
            kerker=("Wortelgrot", 44, 46, 47, 48)),
    4: dict(naam="De Lampionkust", file="quests_z4.json", doel=56, mob="std",
            gebieden={"rotsjes": (50, 52), "bloemeneiland": (51, 52), "vliegereiland": (52, 53), "koraalbaai": (53, 54), "wrak": (54, 55),
                      "mysterie": (55, 56)},
            kerker=("Koraalgrot", 53, 55, 55, 56)),
    5: dict(naam="Hoogvads", file="quests_z5.json", doel=60, mob="std",
            gebieden={"z5_buikgangen": (57, 59), "z5_wolkrand": (58, 60), "z5_staartvlakte": (58, 60), "z5_schuilnest": (58, 60)},
            kerker=("Wolkengrot", 58, 60, 60, 60)),
    6: dict(naam="Het Zijdeland", file="quests_z6.json", doel=66, mob="std",   # (1.11 revamp: band 60-65, raid lv 66; was 69)
            gebieden={"duinen": (60, 62), "palmenkloven": (62, 64), "zoutvlakte": (64, 66), "ruinedal": (66, 68), "moederoase": (68, 70)},
            kerker=("Zingende Zoutgrot", 64, 66, 66, 67)),
    # Z7-verhaal: Vadswatt (band 62-70, the raid lv 70). Target (VASTELAND_REVAMP Ronde 18 + "Correctie levelplafond"): the main line
    # alone ends at ~69-70 before the raid, everything (wards, side, field bosses, the cave run) at ~72-73; never a rush to 100.
    # The "kerker" here is the repeatable Kopermijn run (66-68, De Ontspoorde Boorkop lv 68).
    7: dict(naam="Vadswatt", file="quests_z7.json", doel=70, mob="std",
            gebieden={"z7_zijdeoever": (62, 62), "z7_vadswatt": (62, 64), "z7_hoeves": (64, 66), "z7_kopermijn": (66, 68), "z7_proefveld": (68, 70)},
            kerker=("Kopermijn", 66, 68, 68, 68)),
    # z8: Het Ridderrijk (advice 74-82, the raid lv 80). "vrij": no level lock, so nobody grinds (BOUWPLAN 7: 60 -> 72.4, normal 73.3 -> 81.2)
    8: dict(naam="Het Ridderrijk", file="quests_z8.json", doel=74, mob="std", vrij=True,
            gebieden={"z8_hertenbos": (74, 76), "z8_velden": (76, 78), "z8_kust": (76, 78), "z8_jachtbos": (78, 80), "z8_kroonheuvel": (78, 80),
                      "z8_dassenland": (80, 82)},
            kerker=("De Kroonruine", 78, 80, 80, 79)),
    # z9: Het Opengeslagen Boek (advice 79-86): side quests only, no dungeon, no raid (BOUWPLAN9 6: 81.2 -> 83.7)
    9: dict(naam="Het Opengeslagen Boek", file="quests_z9.json", doel=84, mob="std", vrij=True,
            gebieden={"z9_links": (79, 81), "z9_linkerrand": (80, 82), "z9_haag": (82, 83), "z9_vouw": (81, 82), "z9_rechts": (82, 84), "z9_inkt": (83, 85),
                      "z9_rechterrand": (83, 86)},
            kerker=None),
    # z10-verhaal: De Holle Berg (advice 84-91, the raid lv 90, top 92): main line x1,35 (Beloningen.HOOFD_XP_ZONE10), side quests,
    # De Diepe Mijn (88-89, its last boss lv 89). Target (task): a normal player ~84,6 -> ~91,5
    10: dict(naam="De Holle Berg", file="quests_zone10.json", doel=91, mob="std", vrij=True,
             gebieden={"zone10_gal_12": (84, 85), "zone10_glimgrot": (85, 86), "zone10_dieptal": (86, 87), "zone10_vergeten_rijk": (87, 88),
                       "zone10_kathedraal": (88, 89), "zone10_pers_buiten": (90, 90), "zone10_flank_oost": (90, 91)},
             kerker=("De Diepe Mijn", 88, 89, 89, 89)),
    # z11-contract: Het Keizerrijk (advice 92-100, the raid lv 99, the solo finale lv 100; no dungeon): main line x1,35
    # (Beloningen.HOOFD_XP_ZONE11), SPELEN11 11. Target: a normal player ~91,5 -> 99,4 before the finale, 100 with it
    11: dict(naam="Het Keizerrijk", file="quests_zone11.json", doel=100, mob="std", vrij=True,
             gebieden={"zone11_land1": (92, 94), "zone11_land2": (94, 96), "zone11_stad": (96, 98), "zone11_stempelpaleis": (97, 97),
                       "zone11_trappen": (98, 99), "zone11_kazerne": (99, 99)},
             kerker=None),
}


def mob_xp(zone, lv):
    m = ZONES[zone]["mob"]
    if m == "z1":
        return 16 + 3 * lv
    if m == "z2":
        return 34 + 4 * lv
    return max(1, round(basis(lv) / 55.0))


def baas_std(lv):
    return max(1, round(basis(min(lv, MAX - 1)) * 0.35))


def baas_deel(lv, deel):
    return max(1, round(basis(min(lv, MAX - 1)) * deel))


# boss xp per quest event / objective (estimated boss levels from the registries; z3 bosses cap at lv 50 in Z3Xp)
BAAS_EVENT = {
    "guhs:vr_klodderreus": lambda: 180 + 20 * 4,
    "gebied:zwamtempel": lambda: 1500 + 100 * 20,        # Opperzwam
    "gebied:klodderweide": lambda: 600 + 60 * 8,         # Koning Klodder
    "spion:gevangen": lambda: 900 + 80 * 12,             # Mika-spion
    "gebied:z2_galmhellingen": lambda: 3000 + 120 * 24,  # Galmwolf
    "gebied:z2_spiegelburcht": lambda: 4200 + 150 * 34,  # Spiegelzucht
    "z2_boormeester:verslagen": lambda: 4000 + 140 * 30,
    "z3_taleggio:verslagen": lambda: baas_std(38), "z3_brokkel:verslagen": lambda: baas_std(38),
    "z3_roquefort:verslagen": lambda: baas_std(39), "z3_piepvel:verslagen": lambda: baas_std(41),
    "z3_wortelwurger:verslagen": lambda: baas_std(47), "z3_nestwachter:opgevrolijkt": lambda: baas_std(47),
    "z3_bleu:verslagen": lambda: baas_std(48), "z3_vahoegnir:opgevrolijkt": lambda: baas_std(50),
    "z3_imker:verslagen": lambda: baas_std(47),
    "z4_vliegervanger:verslagen": lambda: baas_std(56), "z4_zeeslurf:opgevrolijkt": lambda: baas_std(54),
    "z5_zilverstaart:verslagen": lambda: baas_std(60), "z5_droom:opgevrolijkt": lambda: baas_std(60),
    "z6:zoutkolos": lambda: baas_std(66), "z6_baas:wormelien": lambda: baas_std(63),
    # Z7-verhaal (bosses of the wezens / kerker slices, Z7_IDS): field bosses, the cave run's Boorkop, the dungeon's Grote Demper
    "z7:stoomwals": lambda: baas_std(66), "z7:vonkenkoningin": lambda: baas_std(69), "z7:grot_klaar": lambda: baas_deel(68, 0.6),
    "z7:kerker_klaar": lambda: baas_std(68),
    "z8:reus": lambda: baas_std(78), "z8:draak": lambda: baas_std(78), "z8:kerker_klaar": lambda: baas_std(79),
    "z9:wolf": lambda: baas_std(82),
    # z10-verhaal: the victim fight of hq06 (Bergeshart, slice bazen) and the raid (first clear, hq08's first step)
    "zone10:hart_klaar": lambda: baas_std(89), "zone10:raid_klaar": lambda: baas_deel(90, 0.5),
    # z11-contract (Z11Ids.MELDINGEN): the four field bosses, the raid (Pecorino 0.5, first clear) and the Keizer (1.0; SPELEN11 11.2)
    "zone11:kudde_vol": lambda: baas_std(93), "zone11:pomp_vol": lambda: baas_std(95), "zone11:kolos_vol": lambda: baas_std(97),
    "zone11:vingerwacht_vol": lambda: baas_std(98), "zone11:raid_klaar": lambda: baas_deel(99, 0.5), "zone11:finale_klaar": lambda: baas_deel(100, 1.0),
}
# optional bosses with no quest (first kill only), per zone
EXTRA_BAZEN = {
    1: [], 2: [], 3: [],
    4: [],
    5: [("Gorgonzola", lambda: baas_std(59)), ("Donderbuik", lambda: baas_std(60))],
    6: [("Astrolabiumwachter", lambda: baas_std(66)), ("Glimmertje", lambda: baas_std(67)), ("Sterrenguh", lambda: baas_std(68)),
        ("Zandwachter", lambda: baas_deel(66, 0.25)), ("Spiegelvizier", lambda: baas_deel(66, 0.25)),
        ("Sterrenbeelden", lambda: baas_deel(66, 0.25)), ("Ringeling", lambda: baas_deel(66, 0.5))],
    # Z7-verhaal: the dungeon's minibosses (De Grote Demper itself is the quest meld z7:kerker_klaar) and the raid De Wijstoren (lv 70,
    # after the story: first clear; kerker + raid requests in Z7_IDS)
    7: [("Ketelsmoor", lambda: baas_std(66)), ("Opperdemper", lambda: baas_std(67)), ("Posterwand", lambda: baas_deel(70, 0.25)),
        ("De Omroep", lambda: baas_deel(70, 0.25)), ("Kanselier Wijsneus", lambda: baas_deel(70, 0.5))],
    # z8: the dungeon's two minibosses, the raid (3 x 0.15, Brie 0.50; first clear)
    8: [("Deurwachters", lambda: baas_deel(78, 0.20)), ("Kruimels", lambda: baas_deel(78, 0.20)), ("De Grote Stempel", lambda: baas_deel(80, 0.15)),
        ("Streng", lambda: baas_deel(80, 0.15)), ("Achtervolging", lambda: baas_deel(80, 0.15)), ("raidbaas", lambda: baas_deel(80, 0.50))],
    # z10-verhaal: the dungeon's first two bosses; the raid's first three parts (Drukduim is hq08's meld)
    10: [("Knipperlicht", lambda: baas_deel(88, 0.20)), ("Stutreus", lambda: baas_deel(89, 0.20)), ("Knarsbeen", lambda: baas_deel(90, 0.15)),
         ("Kwark", lambda: baas_deel(90, 0.15)), ("Buizenpost", lambda: baas_deel(90, 0.15))],
    # z11-contract: the raid's first three parts (Pecorino is the meld zone11:raid_klaar)
    11: [("Wachtrij", lambda: baas_deel(99, 0.15)), ("Camembert", lambda: baas_deel(99, 0.15)), ("Mascarpone", lambda: baas_deel(99, 0.15))],
}

ZIJ = ("zij", "rijdier")


SCHAAL = {}   # what-if: {zone: (main factor, side factor)} (--schaal 4:1.4:1.2)


HOOFD_FACTOR = {2: 0.75, 3: 0.5, 4: 1.10, 5: 0.65, 6: 0.5, 7: 1.35, 8: 1.35, 10: 1.35, 11: 1.35}   # Beloningen.xpFactor (1.11.1)


def zone_van(qid):
    if _zone10plus(qid):
        return _zone10plus(qid)
    return int(qid[1]) if len(qid) > 2 and qid[0] == "z" and qid[1] in "23456789" and qid[2] == "_" else 1

def _zone10plus(qid):
    """z10-contract: "zone10_..." (and higher) = that zone; "z10_".."z20_" stay zone 1's own side quests."""
    if qid.startswith("zone"):
        i = 4
        while i < len(qid) and qid[i].isdigit():
            i += 1
        if i > 4 and i < len(qid) and qid[i] == "_" and int(qid[4:i]) >= 10:
            return int(qid[4:i])
    return 0



def laad(zone):
    pad = os.path.join(QDIR, ZONES[zone]["file"])
    if not os.path.isfile(pad):   # z11-contract: a zone whose quests do not exist yet (zone 11 until its verhaal slice)
        return []
    with open(pad, encoding="utf-8") as f:
        qs = json.load(f)["quests"]
    # the craft steps (quests_ambacht) and the no-man's-land quests (quests_nl, zone 7) belong to their zone too
    for extra in ("quests_ambacht.json", "quests_nl.json"):
        with open(os.path.join(QDIR, extra), encoding="utf-8") as f:
            qs += [q for q in json.load(f)["quests"] if zone_van(q["id"]) == zone]
    for q in qs:   # npc/Beloningen.xpFactor: what is really paid
        if q["soort"] == "hoofd":
            q["beloning"]["xp"] = round(q["beloning"]["xp"] * HOOFD_FACTOR.get(zone, 1.0))
    if zone in SCHAAL:
        fh, fz = SCHAAL[zone]
        for q in qs:
            q["beloning"]["xp"] = round(q["beloning"]["xp"] * (fh if q["soort"] in ("hoofd", "klasse") else fz))
    return qs


def gebied_lv(zone, doel):
    g = ZONES[zone]["gebieden"]
    naam = doel.split(":", 1)[1] if ":" in doel else doel
    for k, (a, b) in g.items():
        if naam == k or naam.startswith(k) or k.startswith(naam):
            return (a + b) // 2
    lo = min(a for a, _b in g.values())
    return lo + 1


def kill_xp(zone, q):
    """Xp from the kills a quest itself asks for (cheer-ups, elites, bosses, drop collecting)."""
    xp = 0
    for d in q["doelen"]:
        s, doel, n = d["soort"], d["doel"], d["n"]
        if s == "opvrolijk":
            xp += n * mob_xp(zone, gebied_lv(zone, doel))
        elif s == "elite":
            xp += 3 * mob_xp(zone, gebied_lv(zone, doel))
        elif s == "baas" or (s == "meld" and doel in BAAS_EVENT):
            f = BAAS_EVENT.get(doel)
            xp += f() if f else 0
        elif s == "verzamel" and d.get("kans", 0) > 0 and d.get("bron", "").startswith("gebied:"):
            xp += round(n / d["kans"]) * mob_xp(zone, gebied_lv(zone, d["bron"].split("|")[0]))
    return xp


# the cave boss's share of a level: GrotBaas.xpFactor (first run) / herhaalFactor (later runs); zone 7 = the Kopermijn (Boorkop.DEEL)
KERKER_BAAS_F = {1: 0.50, 2: 0.75, 3: 0.86, 4: 0.86, 5: 0.50, 6: 0.50, 7: 0.60, 8: 0.35, 10: 0.35}
KERKER_HERHAAL_F = {1: 0.50, 2: 0.60, 3: 0.60, 4: 0.55, 5: 0.45, 6: 0.50, 7: 0.60, 8: 0.35, 10: 0.35}


def kerker_xp(zone, eerste=True):
    if not ZONES[zone]["kerker"]:
        return 0
    _n, lo, hi, elv, blv = ZONES[zone]["kerker"]
    mid = (lo + hi) / 2
    pack = (7 if zone == 1 else 15) * mob_xp(zone, round(mid))
    elite = 3 * mob_xp(zone, elv)
    baas = max(150, round(basis(blv) * (KERKER_BAAS_F if eerste else KERKER_HERHAAL_F)[zone]))
    return pack + elite + baas


def grind_rate(zone, level, kpm):
    """Xp per minute grinding the best area of THIS zone the player can handle (area minLv <= level + 2)."""
    best = None
    for a, b in ZONES[zone]["gebieden"].values():
        if a <= level + 2:
            lv = min(b, max(a, level))
            if best is None or lv > best:
                best = lv
    if best is None:
        best = min(a for a, _b in ZONES[zone]["gebieden"].values())
    return kpm * mob_xp(zone, best), best


ZONE_TOP = {1: 20, 2: 30, 3: 50, 4: 56, 5: 60, 6: 70, 7: 70, 8: 82, 9: 86, 10: 92, 11: 100}   # ZonePoort.TOP


def rem(level, doel):
    """Spelers.xpRem: full up to 3 levels above the target, then -15 % per level, at least 10 % (class level = this level here)."""
    over = level - doel - 3
    return 1.0 if over <= 0 else max(0.1, 1 - 0.15 * over)


REM_VIJAND = (1, 1, 1, 0.70, 0.45, 0.25, 0.15, 0.08)


def rem_vijand(level, doel):
    """Spelers.xpRemVijand (1.11.1): creatures, bosses, caves."""
    over = level - doel
    return 1.0 if over < 0 else REM_VIJAND[over] if over < len(REM_VIJAND) else 0.05


def simuleer(zone, xp_in, met_zij, clears, kpm, extra_bazen, onderweg=0):
    qs = laad(zone)
    hoofd = [q for q in qs if q["soort"] == "hoofd"]
    zij = [q for q in qs if q["soort"] in ZIJ] if met_zij else []
    if met_zij:   # one class advancement (all three are offered; you do the one of your class)
        kl = [q for q in qs if q["soort"] == "klasse"]
        if kl:
            zij.append(kl[0])
    klaar = set()
    xp = xp_in
    poort_min = 0.0
    bron = dict(hoofd=0, zij=0, kills=0, bazen=0, kerker=0)
    cap_bij = None   # X-ZONE1: the quest after which the level cap (70) is reached
    ids_zone = {q["id"] for q in qs}

    def open_(q):
        # prerequisites: done here, from an earlier zone (done), or the mount gate (you own a mount by then)
        return all(n in klaar or n not in ids_zone for n in q["na"])

    def grind_tot(lv):
        nonlocal xp, poort_min
        while level_van(xp) < lv and not ZONES[zone].get("vrij"):
            r, _a = grind_rate(zone, level_van(xp), kpm)
            nodig = min(totaal(level_van(xp) + 1), totaal(lv)) - xp
            poort_min += nodig / r
            xp += nodig

    def doe(q, soort):
        nonlocal xp, cap_bij
        k = kill_xp(zone, q)
        if onderweg:   # mobs you fight on the way to the objective (normal play), at the best area level you can handle
            _r, alv = grind_rate(zone, level_van(xp), 1)
            k += onderweg * mob_xp(zone, alv)
        bron["bazen" if any(d["soort"] == "baas" or d["doel"] in BAAS_EVENT for d in q["doelen"]) else "kills"] += k
        top = ZONE_TOP[zone]
        xp += k * rem_vijand(level_van(xp), top)
        xp += q["beloning"]["xp"] * (1.0 if q["soort"] == "klasse" else rem(level_van(xp), top))
        bron[soort] += q["beloning"]["xp"]
        klaar.add(q["id"])
        if cap_bij is None and level_van(xp) >= MAX:
            cap_bij = q["id"]

    kerker_lo = ZONES[zone]["kerker"][1] if ZONES[zone]["kerker"] else MAX + 9
    gedaan_clears = 0

    def zijrondje():
        nonlocal xp, gedaan_clears
        bezig = True
        while bezig:
            bezig = False
            for q in zij:
                if q["id"] not in klaar and open_(q) and (level_van(xp) >= q["lv"] or ZONES[zone].get("vrij")):
                    doe(q, "zij")
                    bezig = True
        while gedaan_clears < clears and level_van(xp) >= kerker_lo - 1:
            k = kerker_xp(zone, gedaan_clears == 0)
            xp += k * rem_vijand(level_van(xp), ZONES[zone]["kerker"][4])
            bron["kerker"] += k
            gedaan_clears += 1

    for q in hoofd:
        zijrondje()
        grind_tot(q["lv"])
        doe(q, "hoofd")
    zijrondje()
    if extra_bazen:
        for _n, f in EXTRA_BAZEN.get(zone, []):
            k = f()
            xp += k * rem_vijand(level_van(xp), ZONE_TOP[zone])
            bron["bazen"] += k
    # side quests whose level was never met: grind for them only if close (<= 1 level), else skip
    rest = [q for q in zij if q["id"] not in klaar]
    eind_quests = xp
    doel = ZONES[zone]["doel"]
    tekort = max(0, totaal(doel) - eind_quests)
    r, area = grind_rate(zone, level_van(eind_quests), kpm)
    return dict(xp_in=xp_in, lv_in=level_f(xp_in), xp_uit=eind_quests, lv_uit=level_f(eind_quests), poort_min=poort_min,
                tekort=tekort, rest_min=tekort / r if tekort else 0.0, rate=r, area=area, bron=bron, overgeslagen=[q["id"] for q in rest],
                doel=doel, cap_bij=cap_bij)


SCENARIOS = (("A", "hoofd", False, 0), ("B", "hoofd+zij+bazen", True, 0), ("C", "B + 1 kerker-run", True, 1))


def poort(z):
    qs = laad(z)
    if not qs:   # z11-contract: no quests yet (zone 11 before its verhaal slice): the advice entry level
        return ZONE_TOP[z - 1] if z - 1 in ZONE_TOP else 1
    return min(q["lv"] for q in ([q for q in qs if q["soort"] == "hoofd"] or qs))


def keten(met_zij, clears, kpm, onderweg):
    """All six zones in a row; each zone entered at max(own xp, the zone's entry gate); the player grinds to the target first."""
    uit = {}
    xp = 0
    for z in range(1, 12):
        xp = max(xp, totaal(poort(z)))
        r = simuleer(z, xp, met_zij, clears, kpm, extra_bazen=met_zij, onderweg=onderweg)
        uit[z] = r
        xp = max(r["xp_uit"], totaal(r["doel"]))
    return uit


def los(met_zij, clears, kpm, onderweg):
    """Every zone on its own, entered at EXACTLY its entry gate (the player who only just made it: the strict test)."""
    return {z: simuleer(z, totaal(poort(z)), met_zij, clears, kpm, extra_bazen=met_zij, onderweg=onderweg) for z in range(1, 12)}


def puur():
    """Quest xp only, no kills, no grinding at all (a pure cumulative number)."""
    out = {}
    m = s = 0
    for z in range(1, 12):
        qs = laad(z)
        m += sum(q["beloning"]["xp"] for q in qs if q["soort"] == "hoofd")
        kl = [q["beloning"]["xp"] for q in qs if q["soort"] == "klasse"]
        s += sum(q["beloning"]["xp"] for q in qs if q["soort"] == "hoofd" or q["soort"] in ZIJ) + (kl[0] if kl else 0)
        out[z] = (level_f(m), level_f(s))
    return out


def _kerker(z):
    k = ZONES[z]["kerker"]
    return f"{k[0]} (lv {k[1]}-{k[2]})" if k else "-"


def _g(r):
    t = r["poort_min"] + r["rest_min"]
    return f"{t:.0f} min" if t >= 0.5 else "0"


def tabel(kpm, onderweg):
    w = print
    w(f"Aannames: solo, geen bonussen (rust/eten/bond/reeks/groep), grinden {kpm:g} kills/min in de beste mobzone van de zone zelf, "
      f"{onderweg} kills onderweg per quest (normaal spelen).")
    w("A = alleen hoofdquests; B = hoofd + zij + 1 klasse-quest + eerste keer elke baas; C = B + 1 kerker-run (solo).")
    w("Grind = minuten mobs in DEZE zone, voor levelpoorten onderweg + tot het doel.")
    for titel, f in (("Keten (zone binnen op het eigen level uit de vorige zone)", keten),
                     ("Los (zone binnen op PRECIES het poortlevel: de strenge toets)", los)):
        res = {k: f(zij, cl, kpm, onderweg) for k, _n, zij, cl in SCENARIOS}
        w("")
        w(f"### {titel}")
        w("")
        w("| Zone | Doel | Binnen A / B | Uit A | Uit B | Uit C | Grind A | Grind B | Grind C | Grindtempo |")
        w("|---|---|---|---|---|---|---|---|---|---|")
        for z in range(1, 12):
            a, b, c = res["A"][z], res["B"][z], res["C"][z]
            w(f"| {z} {ZONES[z]['naam']} | {a['doel']} | {a['lv_in']:.1f} / {b['lv_in']:.1f} | {a['lv_uit']:.2f} | {b['lv_uit']:.2f} | "
              f"{c['lv_uit']:.2f} | {_g(a)} | {_g(b)} | {_g(c)} | {b['rate']:.0f} xp/min (mobs lv {b['area']}) |")
    res = los(True, 1, kpm, onderweg)
    w("")
    w("### Bronnen per zone (scenario C, los)")
    w("")
    w("| Zone | Hoofd-xp | Zij-xp | Kills (quest + onderweg) | Bazen (1e keer) | 1 kerker-run | Kerker | Zij niet gehaald (level) |")
    w("|---|---|---|---|---|---|---|---|")
    for z in range(1, 12):
        b = res[z]["bron"]
        w(f"| {z} | {b['hoofd']} | {b['zij']} | {b['kills']} | {b['bazen']} | {kerker_xp(z)} | {_kerker(z)} | "
          f"{', '.join(res[z]['overgeslagen']) or '-'} |")
    p = puur()
    w("")
    w("Puur quest-xp vanaf level 1, zonder een enkele kill (cumulatief): "
      + ", ".join(f"z{z} hoofd {p[z][0]:.1f} / alles {p[z][1]:.1f}" for z in p) + ".")


def hoofd_runs_tabel(kpm, onderweg, runs):
    """1101-balans, scenario D: main quests + N dungeon runs (no side quests), los (entered at exactly the gate level)."""
    w = print
    reeks = sorted({0, 2, 3, 4, runs})
    w("")
    w(f"### Alleen hoofd + kerker-runs (scenario D, los, {onderweg} kills onderweg; runs zodra je level >= kerker-minLv - 1)")
    w("")
    w("| Zone | Kerker (1 run) | " + " | ".join(f"Grind {n} runs" for n in reeks) + " | Uit (" + str(runs) + " runs) |")
    w("|---|---|" + "---|" * (len(reeks) + 1))
    for z in range(1, 12):
        rs = {n: simuleer(z, totaal(poort(z)), False, n, kpm, extra_bazen=False, onderweg=onderweg) for n in reeks}
        k = kerker_xp(z)
        if not k:
            continue
        blv = ZONES[z]["kerker"][4]
        w(f"| {z} {ZONES[z]['naam']} | {ZONES[z]['kerker'][0]} {k} xp ({k / stap(blv):.2f} lv van {blv}) | "
          + " | ".join(_g(rs[n]) for n in reeks) + f" | {rs[runs]['lv_uit']:.2f} |")


def keten_samenvatting(kpm):
    """X-ZONE1: the chain for 0 / 2 / 5 kills on the way, and where main+side reaches Levels.MAX."""
    w = print
    w("")
    w("### Keten bij 0 / 2 / 5 kills onderweg per quest (uit-level per zone, A = alleen hoofd, B = hoofd + zij + bazen)")
    w("")
    w("| Kills onderweg | " + " | ".join(f"z{z} A / B" for z in range(1, 12)) + " | B haalt het max-level bij |")
    w("|---|" + "---|" * 7)
    for ow in (0, 2, 5):
        ra, rb = keten(False, 0, kpm, ow), keten(True, 0, kpm, ow)
        cap = next((f"z{z} {rb[z]['cap_bij']}" for z in range(1, 12) if rb[z]["cap_bij"]), "-")
        w(f"| {ow} | " + " | ".join(f"{ra[z]['lv_uit']:.1f} / {rb[z]['lv_uit']:.1f}" for z in range(1, 12)) + f" | {cap} |")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--kpm", type=float, default=2.0)
    ap.add_argument("--onderweg", type=int, default=5)
    ap.add_argument("--zone", type=int, default=0, help="detail of one zone (entered at its gate)")
    ap.add_argument("--runs", type=int, default=3, help="scenario D: main quests + this many dungeon runs (no side quests)")
    ap.add_argument("--schaal", action="append", default=[], help="what-if quest xp: zone:main:side, e.g. 4:1.4:1.2")
    a = ap.parse_args()
    for x in a.schaal:
        z, fh, fz = x.split(":")
        SCHAAL[int(z)] = (float(fh), float(fz))
    if a.zone:
        z = a.zone
        for k, naam, zij, cl in SCENARIOS + (("D", f"hoofd + {a.runs} runs", False, a.runs),):
            r = simuleer(z, totaal(poort(z)), zij, cl, a.kpm, extra_bazen=zij, onderweg=a.onderweg)
            print(f"z{z} {k} {naam:18s} in lv {r['lv_in']:.2f} -> {r['lv_uit']:.2f}; doel {r['doel']}: tekort {r['tekort']} xp = "
                  f"{r['rest_min']:.0f} min (+{r['poort_min']:.0f} min voor poorten) @ {r['rate']:.0f} xp/min; bron {r['bron']}")
        return
    tabel(a.kpm, a.onderweg)
    hoofd_runs_tabel(a.kpm, a.onderweg, a.runs)
    keten_samenvatting(a.kpm)


if __name__ == "__main__":
    sys.exit(main())
