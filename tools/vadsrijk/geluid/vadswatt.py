"""
Z7-ambacht: the music of zone 7, Vadswatt (VASTELAND_REVAMP zone 7 + Ronde 7/8/18): a copper-and-brass steam town on vadskracht,
guh-sweet and a bit silly. The town is SILENT first (Wijsneus' Stiltebevel: muffled music box, a ticking clock, a whisper of a
melody) and brightens ward by ward until it is a lively street-organ town (accordion + glockenspiel + piccolo, tuba oompah).

Timbres from the GM SoundFont: harpsichord 16ths = turning gears, xylophone + woodblocks = clockwork ticks, tubular bells = the
Klokspits, accordion + glockenspiel + piccolo + tuba = the draaiorgel, bassoon + clarinet = the wild inventors, glass/halo pads +
crystal = the pink vadskracht glow, brass for the bosses.

The LEITMOTIF of the zone is HET RADERLIED (4 bars of 4/4, see RaderStuk): do do mi sol | do' . ti la sol mi sol | fa fa la fa mi
re | do. Ticking eighths like a gear train. In minor (the silent town) it sounds lost; in major (the lit town) it is the town song.
It is quoted in the town tunes, the hoeves theme, the stingers and in the last phase of Kanselier Wijsneus (the whole town plays it
back at him).

Pieces (group/name -> sounds/vadsrijk/muziek/<group>/<name>.ogg):
  gebied/  vadswatt_oever, vadswatt_hoeves, vadswatt_kopermijn, vadswatt_proefveld, vadswatt_proefveld_nacht
  stad/    vadswatt_1, vadswatt_2 (silent: muffled, render option "dof"), vadswatt_half_1, vadswatt_half_2 (first lights),
           vadswatt_luid_1, vadswatt_luid_2 (lit: the street organ)
  baas/    stoomwals, vonkenkoningin (field); ketelsmoor, opperdemper, grote_demper (dungeon); boorkop (Kopermijn);
           posterwand, omroep, wijsneus (raid)  + every one's _fase loop
  fanfare/ the same 9
  stinger/ wijk_licht (a ward lights up), centrale (the Centrale awakens)
"""
from componist import Stuk
from vormen import baas, fanfare, gebied


def _g(**k):
    d = {"gain": 0.8, "galm": 0.45}
    d.update(k)
    return d


class RaderStuk(Stuk):
    """A Stuk whose leitmotif is Het Raderlied (the zone-7 town song) instead of the Vadsrijk motif (same 4-bar 4/4 shape)."""
    LEIDMOTIEF = [
        (0, 0, .5, 0), (0, .5, .5, 0), (0, 1, .5, 2), (0, 1.5, .5, 4), (0, 2, 2, 7),
        (1, 0, .5, 6), (1, .5, .5, 5), (1, 1, 1, 4), (1, 2, 1, 2), (1, 3, 1, 4),
        (2, 0, .5, 3), (2, .5, .5, 3), (2, 1, .5, 5), (2, 1.5, .5, 3), (2, 2, 1, 2), (2, 3, 1, 1),
        (3, 0, 2.5, 0), (3, 3, .5, 4), (3, 3.5, .5, 0),
    ]
    LEIDMOTIEF_AKKOORDEN = "1 5,1 4,5 1"


# ------------------------------------------------------------------------------------------------ percussion (GM kit keys)
TIK, TAK, TRIANGEL, HAT, OPENHAT, KICK, SNARE, KLAP, BEL, CLAVES = 76, 77, 81, 42, 46, 36, 38, 39, 53, 75


def _zacht(patroon, f):
    return [(b, k, int(v * f)) for b, k, v in patroon]


TIKTAK = [(0, TIK, 40), (1, TAK, 32), (2, TIK, 40), (3, TAK, 32)]
TIKTAK3 = [(0, TIK, 40), (1, TAK, 30), (2, TAK, 30)]
KLOKWERK = [(b * 0.5, TIK if b % 2 == 0 else TAK, 34 if b % 2 == 0 else 26) for b in range(8)]
POLKA = [(0, KICK, 58), (1, SNARE, 44), (2, KICK, 54), (3, SNARE, 46), (0.5, HAT, 28), (1.5, HAT, 28), (2.5, HAT, 28), (3.5, HAT, 30)]
WALS = [(0, KICK, 54), (1, HAT, 30), (2, HAT, 30), (1, TRIANGEL, 22)]
STOOM = [(0, KICK, 76), (0.5, OPENHAT, 38), (1, SNARE, 62), (1.5, HAT, 40), (2, KICK, 72), (2.5, KICK, 50), (3, SNARE, 64),
         (3.5, OPENHAT, 42)]
STOOM_ZWAAR = STOOM + [(0.75, HAT, 34), (1.75, HAT, 34), (2.75, HAT, 34), (3.75, SNARE, 44)]
STAMP = [(0, KICK, 84), (1, KICK, 70), (1.5, KLAP, 50), (2, KICK, 82), (3, KICK, 70), (3.5, KLAP, 54)]
TAIKO = [(0, 45, 76), (1, 45, 50), (2, 45, 70), (2.5, 45, 48), (3, 50, 60)]


def _fase(drie=False, extra=None, koor=62):
    """The zone-7 last phase: steam-hammer drums, a timpani pulse, a harpsichord gear ostinato in 16ths and a choir pad."""
    l = [("slag", "slagwerk", STOOM_ZWAAR if not drie else [(0, KICK, 80), (0.5, HAT, 40), (1, SNARE, 64), (1.5, HAT, 40), (2, SNARE, 60),
                                                             (2.5, OPENHAT, 44)], _g(gain=0.62, galm=0.2)),
         ("slag", "pauk", [(0, 41, 62), (2, 36, 56)] if drie else [(0, 41, 64), (2, 36, 58), (3.5, 36, 50)], _g(gain=0.6, galm=0.3)),
         ("ostinato", "klavecimbel", 67, 50, _g(gain=0.45, galm=0.35, figuur=(0, 7, 12) if drie else (0, 7, 12, 7), stap=0.25)),
         ("pad", "koor", koor, 52, _g(gain=0.5, galm=0.5, n=4))]
    return l + (extra or [])


# ------------------------------------------------------------------------------------------------------------- area themes
GEBIEDEN = [
    # De Zijdeoever + het land rond de stad (lv 62): green canal banks, paddle boats, the silent skyline with a wisp of steam.
    # A gentle canal waltz, clarinet over a rocking dulcimer, a far clock bell.
    dict(naam="vadswatt_oever", toon="F", modus="mixo", bpm=88, maat=3, seed=7101, rustig=True,
         A="1 7 4 1 | 1 4 7 1", B="4 1 7 4 | 2m 4 5 5",
         melodie=("klarinet", 64, 81, 72), melodie2=("hakkebord", 69, 86, 70), melodieB=("fluit", 72, 88, 70),
         begeleiding=[("arp", "harp", 60, 0.5, "golf", 46, _g()), ("bas", "contrabas", 41, "wals", 48, _g(gain=0.6)),
                      ("pad", "strijkers", 60, 34, _g(gain=0.45))],
         vol=[("slag", "slagwerk", _zacht(TIKTAK3, 0.6), _g(gain=0.3, galm=0.3)), ("slag", "buisklok", [(0, 77, 22)], _g(gain=0.22, galm=0.7))],
         intro=[("arp", "harp", 60, 0.5, "golf", 42, _g())], echo=("hakkebord", 0.75, 0.4, 12)),
    # De Hoeves (lv 64-66): steam farms, windmills, harvester automatons going tick-tock. A cheerful 4/4 with accordion + xylophone,
    # woodblock clockwork and pizzicato; the Raderlied in B on the music box.
    dict(naam="vadswatt_hoeves", toon="G", modus="majeur", bpm=108, maat=4, seed=7102, leidmotief="B", klasse=RaderStuk,
         A="1 4 5 1 | 6m 4 5 1", B="",
         melodie=("accordeon", 67, 84, 72), melodie2=("xylofoon", 72, 89, 74), melodieB=("speeldoos", 74, 91, 72),
         begeleiding=[("bas", "pizz", 43, "kwart", 52, _g(gain=0.7)), ("wals", "gitaar", 59, 42, _g()),
                      ("slag", "slagwerk", _zacht(TIKTAK, 0.7), _g(gain=0.32, galm=0.2))],
         vol=[("tegen", "fagot", 50, 44, _g(gain=0.55)), ("arp", "glocken", 84, 1.0, "op", 30, _g(gain=0.3))],
         intro=[("slag", "slagwerk", _zacht(TIKTAK, 0.7), _g(gain=0.32, galm=0.2)), ("bas", "pizz", 43, "kwart", 46, _g(gain=0.7))]),
    # De Kopermijn (lv 66-68): green copper veins, mine carts, broken drill automatons, drips. Slow dorian kalimba + marimba,
    # a low anvil bell, drops.
    dict(naam="vadswatt_kopermijn", toon="A", modus="dorisch", bpm=70, maat=4, seed=7103, rustig=True, kort=True,
         A="1 7 4 1 | 1 4 7 1", B="4 5m 1 1 | 4 7 5m 5m",
         melodie=("kalimba", 67, 84, 74), melodie2=("marimba", 64, 81, 72), melodieB=("vibrafoon", 69, 86, 68),
         begeleiding=[("pad", "warmpad", 57, 36, _g(gain=0.5)), ("bas", "contrabas", 40, "heel", 48, _g(gain=0.65)),
                      ("arp", "druppels", 76, 1.0, "neer", 36, _g(gain=0.3, galm=0.6))],
         vol=[("slag", "buisklok", [(0, 57, 30), (2.5, 57, 18)], _g(gain=0.3, galm=0.6)), ("slag", "slagwerk", _zacht(TIKTAK, 0.45), _g(gain=0.25))],
         intro=[("pad", "warmpad", 57, 32, _g(gain=0.5))], echo=("kalimba", 0.75, 0.4, 12)),
    # Het Proefveld by day (lv 68-70): the inventors' test field, craters, launch pads, the broken zeppelin. Quirky: bassoon +
    # piccolo, harpsichord gears, a woodblock tick.
    dict(naam="vadswatt_proefveld", toon="D", modus="mixo", bpm=116, maat=4, seed=7104,
         A="1 7 1 4 | 1 7 4 1", B="4 4 7 7 | 4 2m 5 5",
         melodie=("fagot", 50, 67, 78), melodie2=("piccolo", 76, 93, 66), melodieB=("klarinet", 64, 81, 74),
         begeleiding=[("ostinato", "klavecimbel", 62, 44, _g(gain=0.5, figuur=(0, 7, 12, 7), stap=0.25)),
                      ("bas", "pizz", 38, "kwart", 54, _g(gain=0.7)), ("slag", "slagwerk", _zacht(KLOKWERK, 0.8), _g(gain=0.3, galm=0.2))],
         vol=[("arp", "xylofoon", 79, 0.5, "op", 32, _g(gain=0.3)), ("pad", "glaspad", 62, 30, _g(gain=0.35))],
         intro=[("ostinato", "klavecimbel", 62, 40, _g(gain=0.5, figuur=(0, 7, 12, 7), stap=0.25))]),
    # Het Proefveld at night: the Grote Teslatoren hums, sparks dance between the coils. Pink glow: halo pad, crystal arps, a
    # vibraphone melody in harmonic minor, slow.
    dict(naam="vadswatt_proefveld_nacht", toon="D", modus="harm", bpm=72, maat=4, seed=7105, rustig=True, kort=True,
         A="1 6 4 5M | 1 6 2d 5M", B="6 3 4 1 | 6 4 5M 5M",
         melodie=("vibrafoon", 64, 81, 70), melodie2=("celesta", 72, 88, 64), melodieB=("glaspad", 62, 79, 60),
         begeleiding=[("pad", "halopad", 57, 36, _g(gain=0.45)), ("arp", "kristal", 74, 1.0, "neer", 34, _g(gain=0.35, galm=0.6)),
                      ("bas", "contrabas", 38, "heel", 42, _g(gain=0.55))],
         intro=[("pad", "halopad", 57, 32, _g(gain=0.45))], echo=("kristal", 1.0, 0.35, 12)),
]

# ------------------------------------------------------------------------------------------------------------- town tunes
# vadswatt_1/_2 = the SILENT town (Stiltebevel): soft, slow, few notes, rendered muffled ("dof"): a music box behind a wall.
# vadswatt_half_* = the first wards lit: the Raderlied wakes up. vadswatt_luid_* = the town lit: the street organ.
STEDEN = [
    dict(naam="vadswatt_1", toon="D", modus="mineur", bpm=66, maat=4, seed=7201, rustig=True, kort=True, leidmotief="A",
         klasse=RaderStuk, A="", B="6 3 4 5 | 6 4 5 1",
         melodie=("speeldoos", 69, 86, 58), melodie2=("celesta", 72, 88, 54), melodieB=("vibrafoon", 67, 84, 52),
         begeleiding=[("pad", "warmpad", 57, 30, _g(gain=0.45)), ("slag", "slagwerk", _zacht(TIKTAK, 0.5), _g(gain=0.28, galm=0.3)),
                      ("bas", "contrabas", 38, "heel", 38, _g(gain=0.5))],
         intro=[("slag", "slagwerk", _zacht(TIKTAK, 0.5), _g(gain=0.28, galm=0.3))]),
    dict(naam="vadswatt_2", toon="G", modus="dorisch", bpm=62, maat=3, seed=7202, rustig=True, kort=True,
         A="1 4 1 7 | 1 4 7 1", B="4 7 1 1 | 4 7 5m 5m",
         melodie=("klarinet", 62, 79, 52), melodie2=("vibrafoon", 67, 84, 50), melodieB=("speeldoos", 72, 86, 50),
         begeleiding=[("bas", "pizz", 43, "wals", 40, _g(gain=0.55)), ("slag", "slagwerk", _zacht(TIKTAK3, 0.45), _g(gain=0.25)),
                      ("pad", "glaspad", 62, 26, _g(gain=0.35))],
         intro=[("slag", "slagwerk", _zacht(TIKTAK3, 0.45), _g(gain=0.25))]),
    dict(naam="vadswatt_half_1", toon="C", modus="majeur", bpm=84, maat=4, seed=7211, leidmotief="A", klasse=RaderStuk,
         A="", B="4 1 6m 5 | 4 1 2m 5",
         melodie=("speeldoos", 72, 89, 70), melodie2=("glocken", 76, 93, 62), melodieB=("hakkebord", 67, 86, 70),
         begeleiding=[("arp", "harp", 60, 0.5, "golf", 44, _g()), ("bas", "pizz", 36, "kwart", 48, _g(gain=0.6)),
                      ("slag", "slagwerk", _zacht(TIKTAK, 0.6), _g(gain=0.3))],
         vol=[("pad", "strijkers", 60, 34, _g(gain=0.45))],
         intro=[("arp", "harp", 60, 0.5, "golf", 40, _g())]),
    dict(naam="vadswatt_half_2", toon="A", modus="mixo", bpm=96, maat=4, seed=7212,
         A="1 7 4 1 | 6m 4 7 1", B="4 1 7 7 | 4 2m 5 5",
         melodie=("accordeon", 64, 81, 66), melodie2=("celesta", 72, 88, 62), melodieB=("klarinet", 64, 81, 66),
         begeleiding=[("wals", "gitaar", 57, 40, _g()), ("bas", "contrabas", 45, "kwart", 46, _g(gain=0.6)),
                      ("slag", "slagwerk", _zacht(KLOKWERK, 0.6), _g(gain=0.28))],
         vol=[("arp", "glocken", 81, 1.0, "op", 28, _g(gain=0.3))],
         intro=[("wals", "gitaar", 57, 36, _g())]),
    # the lit town: the draaiorgel polka on the Raderlied (accordion + piccolo + glockenspiel, tuba oompah)
    dict(naam="vadswatt_luid_1", toon="F", modus="majeur", bpm=120, maat=4, seed=7221, leidmotief="A", klasse=RaderStuk,
         A="", B="4 1 5 1 | 4 1 2m,5 1",
         melodie=("accordeon", 65, 84, 80), melodie2=("piccolo", 77, 93, 70), melodieB=("glocken", 77, 93, 70),
         begeleiding=[("bas", "tuba", 41, "kwart", 60, _g(gain=0.75)), ("wals", "accordeon", 60, 44, _g(gain=0.5)),
                      ("slag", "slagwerk", _zacht(POLKA, 0.8), _g(gain=0.38, galm=0.2))],
         vol=[("arp", "glocken", 84, 0.5, "op", 32, _g(gain=0.3)), ("tegen", "klarinet", 62, 44, _g(gain=0.5))],
         intro=[("bas", "tuba", 41, "kwart", 56, _g(gain=0.75)), ("slag", "slagwerk", _zacht(POLKA, 0.8), _g(gain=0.38, galm=0.2))],
         verdubbel=("xylofoon", 12, 0, 40, 0.35, 0.4)),
    # the Marktplein waltz round the Stoomcarrousel
    dict(naam="vadswatt_luid_2", toon="Bb", modus="majeur", bpm=138, maat=3, seed=7222,
         A="1 1 5 5 | 4 1 5 1", B="6m 3m 4 1 | 2m 5 1 5",
         melodie=("accordeon", 65, 84, 78), melodie2=("glocken", 77, 93, 66), melodieB=("fluit", 72, 89, 72),
         begeleiding=[("bas", "tuba", 46, "wals", 58, _g(gain=0.75)), ("wals", "speeldoos", 70, 40, _g(gain=0.5)),
                      ("slag", "slagwerk", _zacht(WALS, 0.8), _g(gain=0.32))],
         vol=[("arp", "xylofoon", 82, 0.5, "golf", 30, _g(gain=0.3)), ("pad", "strijkers", 62, 34, _g(gain=0.45))],
         intro=[("bas", "tuba", 46, "wals", 54, _g(gain=0.75))]),
]

# ------------------------------------------------------------------------------------------------------------- boss themes
BAZEN = [
    # ---- field bosses
    # De Ontspoorde Stoomwals (a giant copper road roller, laps round the platteland by day): a stomping steam march, tuba + horn,
    # steam-hammer drums, a chugging pizzicato
    dict(naam="stoomwals", toon="C", modus="mixo", bpm=116, maat=4, seed=7301,
         A="1 7 1 4 | 1 7 4 1", B="4 4 7 7 | 4 2m 5 5",
         melodie=("hoorn", 58, 74, 90), melodie2=("trompet", 64, 81, 84),
         begeleiding=[("ostinato", "contrabas", 36, 64, _g(gain=0.85, figuur=(0, 0, 7, 0, 10, 0, 7, 0))),
                      ("slag", "slagwerk", STOOM, _g(gain=0.7, galm=0.2)), ("bas", "tuba", 36, "kwart", 62, _g(gain=0.7))],
         vol=[("arp", "xylofoon", 72, 0.5, "golf", 44, _g(gain=0.45)), ("pad", "koper", 55, 44, _g(gain=0.45))],
         verdubbel=("trombone", -12, 0, 58, 0.55, 0.3),
         fase=_fase(extra=[("slag", "slagwerk", STAMP, _g(gain=0.45))]),
         fanfare=dict(lead="hoorn", koper="tuba", glans="glocken")),
    # De Vonkenkoningin (at night round the Grote Teslatoren, lightning arcs between the coils): crackling crystal arps, a fast
    # violin line, a glass pad, taiko
    dict(naam="vonkenkoningin", toon="E", modus="harm", bpm=132, maat=4, seed=7302,
         A="1 6 2d 5M | 1 6 4 5M", B="6 7 1 1 | 6 4 5M 5M",
         melodie=("viool", 64, 84, 88), melodie2=("vibrafoon", 69, 86, 84),
         begeleiding=[("ostinato", "kristal", 76, 46, _g(gain=0.5, figuur=(0, 7, 12, 15, 12, 7), stap=0.25)),
                      ("slag", "taiko", TAIKO, _g(gain=0.75)), ("bas", "contrabas", 40, "kwint", 60, _g(gain=0.8)),
                      ("slag", "slagwerk", _zacht(STOOM, 0.7), _g(gain=0.5))],
         vol=[("pad", "glaspad", 64, 44, _g(gain=0.5)), ("slag", "pauk", [(0, 40, 52)], _g(gain=0.5))],
         verdubbel=("glocken", 12, 0, 44, 0.4, 0.5),
         fase=_fase(extra=[("arp", "kristal", 88, 0.25, "neer", 44, _g(gain=0.4, galm=0.6))]),
         fanfare=dict(lead="viool", glans="kristal")),
    # ---- dungeon: Het Hart van de Centrale
    # Ketelsmoor (a boiler golem in the Ketelzaal): heavy and hot, bassoon + trombone, an oompah of pressure valves
    dict(naam="ketelsmoor", toon="F", modus="mineur", bpm=112, maat=4, seed=7311,
         A="1 7 6 5 | 1 7 4 5", B="6 7 1 1 | 4 4 5 5",
         melodie=("trombone", 53, 70, 90, 1.0, 0.3), melodie2=("fagot", 50, 67, 86),
         begeleiding=[("bas", "tuba", 41, "kwart", 64, _g(gain=0.8)), ("slag", "slagwerk", STOOM, _g(gain=0.65, galm=0.2)),
                      ("ostinato", "pizz", 53, 56, _g(figuur=(0, 12, 7, 12), stap=0.5))],
         vol=[("pad", "koper", 53, 46, _g(gain=0.5)), ("slag", "pauk", [(0, 41, 52), (2, 36, 44)], _g(gain=0.5))],
         verdubbel=("hoorn", 12, 0, 54, 0.5, 0.35), fase=_fase(),
         fanfare=dict(lead="trombone", koper="tuba", glans="glocken")),
    # Opperdemper Sus (the Dempers' boss, hushes everything): a sneaky tiptoe, muted trumpet-ish clarinet + pizzicato, woodblocks
    dict(naam="opperdemper", toon="A", modus="harm", bpm=124, maat=4, seed=7312,
         A="1 1 6 6 | 1 1 4 5M", B="4 4 1 1 | 6 2d 5M 5M",
         melodie=("klarinet", 64, 81, 84), melodie2=("xylofoon", 69, 86, 80),
         begeleiding=[("ostinato", "pizz", 45, 58, _g(figuur=(0, 12, 7, 12, 0, 12, 8, 7), stap=0.5)),
                      ("slag", "slagwerk", KLOKWERK + [(0, KICK, 50), (2, KICK, 46)], _g(gain=0.55, galm=0.2)),
                      ("bas", "contrabas", 45, "kwart", 56, _g(gain=0.75))],
         vol=[("pad", "tremolo", 64, 40, _g(gain=0.45)), ("slag", "pauk", [(0, 45, 46)], _g(gain=0.45))],
         verdubbel=("piccolo", 12, 0, 44, 0.4, 0.3), fase=_fase(),
         fanfare=dict(lead="klarinet", glans="glocken")),
    # De Grote Demper (Kootje van Wijsneus, the dempdeken over the core): grand and heavy-hearted, cello + choir, a giant slow
    # gear (tubular bells), the last phase = the blanket pulled off (brass + choir + bells, the Centrale's heartbeat in taiko)
    dict(naam="grote_demper", toon="D", modus="harm", bpm=100, maat=4, seed=7313,
         A="1 6 4 5M | 1 6 2d 5M", B="6 3 4 1 | 6 4 5M 5M",
         melodie=("cello", 50, 67, 90, 1.0, 0.4), melodie2=("koor", 62, 79, 76),
         begeleiding=[("bas", "contrabas", 38, "kwint", 60, _g(gain=0.8)), ("slag", "buisklok", [(0, 62, 40), (2, 57, 30)], _g(gain=0.35, galm=0.6)),
                      ("ostinato", "klavecimbel", 62, 42, _g(gain=0.45, figuur=(0, 7, 12, 7), stap=0.5)),
                      ("slag", "slagwerk", _zacht(STOOM, 0.8), _g(gain=0.5, galm=0.3))],
         vol=[("pad", "strijkers", 57, 44, _g(gain=0.55)), ("slag", "pauk", [(0, 38, 52)], _g(gain=0.55))],
         verdubbel=("hoorn", 12, 0, 56, 0.55, 0.45),
         fase=_fase(extra=[("slag", "taiko", TAIKO, _g(gain=0.7)), ("arp", "glocken", 81, 0.5, "golf", 40, _g(gain=0.4))]),
         fase_dubbel=("koper", 12, 0, 60, 0.55, 0.4),
         fanfare=dict(lead="hoorn", glans="celesta", zacht=True, bpm=100)),
    # ---- the Kopermijn run: De Ontspoorde Boorkop (a runaway drill head at the bottom of the lift shaft): a drilling ostinato,
    # marimba + horn, a pounding kick
    dict(naam="boorkop", toon="G", modus="dorisch", bpm=128, maat=4, seed=7321,
         A="1 7 4 1 | 1 7 5m 1", B="4 4 7 7 | 4 2 5m 5m",
         melodie=("hoorn", 55, 72, 90), melodie2=("marimba", 67, 84, 84),
         begeleiding=[("ostinato", "contrabas", 43, 64, _g(gain=0.85, figuur=(0, 0, 12, 0, 10, 0, 7, 0), stap=0.25)),
                      ("slag", "slagwerk", STOOM_ZWAAR, _g(gain=0.7, galm=0.2)), ("slag", "taiko", TAIKO, _g(gain=0.6))],
         vol=[("arp", "kalimba", 74, 0.5, "golf", 44, _g(gain=0.45)), ("pad", "koper", 55, 44, _g(gain=0.45))],
         verdubbel=("trombone", -12, 0, 58, 0.55, 0.3), fase=_fase(),
         fanfare=dict(lead="hoorn", glans="xylofoon")),
    # ---- raid: De Wijstoren (the raid of silence: the raid slice may drop parts of it; here the full themes)
    # 1. De Posterwand (posters come alive): a paper-rustle march, xylophone + snare, trumpet calls
    dict(naam="posterwand", toon="Bb", modus="mixo", bpm=120, maat=4, seed=7331,
         A="1 7 1 4 | 1 7 4 1", B="4 4 7 7 | 4 2m 5 5",
         melodie=("trompet", 62, 79, 88), melodie2=("xylofoon", 70, 89, 82),
         begeleiding=[("slag", "slagwerk", STOOM + [(0.25, SNARE, 30), (2.25, SNARE, 30)], _g(gain=0.65, galm=0.2)),
                      ("bas", "tuba", 34, "kwart", 60, _g(gain=0.75)), ("ostinato", "pizz", 58, 52, _g(figuur=(0, 7, 12, 7), stap=0.5))],
         vol=[("pad", "koper", 58, 44, _g(gain=0.45)), ("arp", "glocken", 82, 0.5, "op", 36, _g(gain=0.35))],
         verdubbel=("piccolo", 12, 0, 44, 0.4, 0.3), fase=_fase(),
         fanfare=dict(lead="trompet", glans="glocken")),
    # 2. De Omroep (the Keizerlijke horns mute a player): blaring brass against a hushed pad, an organ, triangle ticks
    dict(naam="omroep", toon="C", modus="harm", bpm=126, maat=4, seed=7332,
         A="1 1 6 6 | 1 1 2d 5M", B="4 4 1 1 | 6 2d 5M 5M",
         melodie=("koper", 60, 77, 90), melodie2=("orgel", 60, 79, 80),
         begeleiding=[("ostinato", "contrabas", 36, 62, _g(gain=0.8, figuur=(0, 0, 7, 0, 8, 0, 7, 0))),
                      ("slag", "slagwerk", STOOM + [(1, TRIANGEL, 30), (3, TRIANGEL, 30)], _g(gain=0.65, galm=0.2)),
                      ("pad", "halopad", 60, 40, _g(gain=0.45))],
         vol=[("slag", "pauk", [(0, 36, 56), (2, 43, 48)], _g(gain=0.55)), ("arp", "klavecimbel", 72, 0.25, "golf", 40, _g(gain=0.4))],
         verdubbel=("trombone", -12, 0, 60, 0.6, 0.3), fase=_fase(),
         fanfare=dict(lead="koper", glans="tinkel")),
    # 3. Kanselier Wijsneus (the Wijsvinger points: that spot goes silent): a pompous chancellor's minuet in 3/4, harpsichord +
    # trumpet; his last phase: the whole town plays the Raderlied back at him (choir + brass, see raderlied_koor)
    dict(naam="wijsneus", toon="D", modus="harm", bpm=144, maat=3, seed=7333, klasse=RaderStuk,
         A="1 6 4 5M | 1 6 2d 5M", B="1 5,1 4,5 1 | 1 5,1 4,5 1",
         melodie=("trompet", 62, 81, 90), melodie2=("klavecimbel", 66, 86, 84),
         begeleiding=[("bas", "tuba", 38, "wals", 62, _g(gain=0.8)), ("wals", "snelstrijk", 62, 50, _g(gain=0.6)),
                      ("slag", "slagwerk", [(0, KICK, 72), (1, HAT, 40), (2, SNARE, 52), (2.5, HAT, 36)], _g(gain=0.6, galm=0.25))],
         vol=[("arp", "glocken", 86, 0.5, "golf", 40, _g(gain=0.4, galm=0.6)), ("pad", "koper", 57, 46, _g(gain=0.5))],
         verdubbel=("piccolo", 12, 0, 44, 0.45, 0.4),
         fase=_fase(drie=True, extra=[("arp", "glocken", 90, 0.25, "golf", 44, _g(gain=0.4, galm=0.6))]),
         fase_dubbel=("koper", 12, 0, 62, 0.55, 0.35),
         fanfare=dict(lead="trompet", glans="glocken")),
]


# ------------------------------------------------------------------------------------------------------------- post-passes
def raderlied_koor(st, spec):
    """Wijsneus' last phase: the choir + accordion sing the Raderlied (major) over the B section (bars 11-18 of the loop), in 3/4."""
    st.spoor("koor_raderlied", "koor", 0.55, 0.5)
    st.spoor("orgel_raderlied", "accordeon", 0.5, 0.4)
    B = st.maat
    start = (2 + 8) * B   # intro (2 bars) + A (8 bars)
    for herhaal in range(2):
        t0 = start + herhaal * 4 * B
        for bar, beat, dur, g in st.LEIDMOTIEF:
            o, d = divmod(g, 7)
            k = 62 + [0, 2, 4, 5, 7, 9, 11][d] + 12 * o   # (sung in D MAJOR: the town's happy song against his minor)
            st.noot("koor_raderlied", t0 + bar * B + beat * 0.75, dur * 0.75 * 0.95, k, 66 + (6 if beat == 0 else 0))
            st.noot("orgel_raderlied", t0 + bar * B + beat * 0.75, dur * 0.75 * 0.9, k + 12, 54)
    return st


def _gebied(s):
    s.setdefault("klasse", Stuk)
    return gebied(s)


def _baas(s, fase=False):
    s.setdefault("klasse", Stuk)
    st = baas(s, fase=fase)
    if fase and s["naam"] == "wijsneus":
        raderlied_koor(st, s)
    return st


def _fanfare(s):
    s.setdefault("klasse", Stuk)
    return fanfare(s)


# ------------------------------------------------------------------------------------------------------------- stingers
def stinger_wijk_licht():
    """A ward lights up: a soft steam whoosh (harp + celesta up), the first bar of the Raderlied on the music box, a bright chord
    with glockenspiel sparkling down and a little tubular-bell clock strike (~5 s)."""
    st = RaderStuk("wijk_licht", "C", "majeur", 100, 4, seed=7401)
    st.zet_akkoorden(0, "1 1 1")
    st.spoor("harp", "harp", 0.9, 0.5)
    st.spoor("cel", "celesta", 0.7, 0.5)
    k = 48
    for i in range(12):
        st.noot("harp", i * 0.06, 1.5, k, 46 + i * 3)
        st.noot("cel", i * 0.06 + 0.03, 0.8, k + 12, 40 + i * 2)
        k = st.stap(k, 1)
    st.spoor("doos", "speeldoos", 0.95, 0.55)
    for bar, beat, dur, g in st.LEIDMOTIEF[:5]:
        o, d = divmod(g, 7)
        st.noot("doos", 1 + beat, dur * 0.95, 72 + st.schaal[d] + 12 * o, 82)
    st.spoor("pad", "strijkers", 0.6, 0.5)
    for kk in (60, 64, 67, 72):
        st.noot("pad", 1, 6, kk, 46)
    st.spoor("glo", "glocken", 0.5, 0.6)
    for i, kk in enumerate((96, 91, 88, 84, 79, 76)):
        st.noot("glo", 4.5 + i * 0.17, 1.2, kk, 58 - i * 3)
    st.spoor("bel", "buisklok", 0.5, 0.7)
    st.noot("bel", 5, 3, 72, 60)
    st.noot("bel", 5.6, 3, 67, 52)
    return st


def stinger_centrale():
    """The Centrale awakens: a low gear starting to turn (contrabass + timpani roll speeding up), the Raderlied in full on brass
    and choir over harp waves, a big F major chord, bells (~10 s)."""
    st = RaderStuk("centrale", "F", "majeur", 92, 4, seed=7402)
    st.zet_akkoorden(0, "1 5,1 4,5 1")
    st.spoor("bas", "contrabas", 0.7, 0.35)
    st.spoor("pauk", "pauk", 0.65, 0.4)
    for i in range(16):
        st.noot("pauk", i * (0.5 - i * 0.02), 0.15, 41, 30 + i * 3)
    st.noot("bas", 0, 4, 29, 60)
    st.spoor("harp", "harp", 0.85, 0.55)
    for bar in range(4):
        for i in range(8):
            st.noot("harp", 4 + bar * 4 + i * 0.5, 1.6, 53 + [0, 7, 12, 16, 19, 16, 12, 7][i], 46)
    st.spoor("koper", "koper", 0.8, 0.45)
    st.spoor("koor", "koor", 0.6, 0.55)
    for bar, beat, dur, g in st.LEIDMOTIEF:
        o, d = divmod(g, 7)
        kk = 65 + st.schaal[d] + 12 * o
        st.noot("koper", 4 + bar * 4 + beat, dur * 0.95, kk, 84)
        st.noot("koor", 4 + bar * 4 + beat, dur * 0.95, kk - 12, 60)
    eind = 20
    st.spoor("str", "strijkers", 0.65, 0.5)
    for kk in (53, 57, 60, 65, 69, 72):
        st.noot("str", eind, 5, kk + 12, 60)
        st.noot("koper", eind, 5, kk, 70)
    st.noot("bas", eind, 5, 29, 70)
    st.noot("pauk", eind, 2, 41, 86)
    st.spoor("glo", "glocken", 0.5, 0.65)
    for i, kk in enumerate((89, 93, 96, 101, 105)):
        st.noot("glo", eind + i * 0.15, 1.8, kk, 54)
    st.spoor("bel", "buisklok", 0.5, 0.7)
    for i, kk in enumerate((77, 72, 74, 65)):
        st.noot("bel", eind + 1 + i * 0.6, 3, kk, 56)
    return st


STINGERS = [stinger_wijk_licht, stinger_centrale]

GEBIED_NAMEN = [s["naam"] for s in GEBIEDEN]
STAD_NAMEN = [s["naam"] for s in STEDEN]
BAAS_NAMEN = [s["naam"] for s in BAZEN]
STINGER_NAMEN = [f.__name__.replace("stinger_", "") for f in STINGERS]
# the silent town tunes are rendered muffled: a low-pass on the whole mix (render option "dof", maak_muziek.py)
DOF = {"vadswatt_1": 1800, "vadswatt_2": 1800}


def alle():
    """[(group, name, make(), render options)] for maak_muziek (via stukken.alle())."""
    l = []
    for s in GEBIEDEN:
        galm = 3.2 if s.get("rustig") else 2.6
        l.append(("gebied", s["naam"], (lambda s=s: _gebied(s)), {"galm": galm, "rms": -25.0, "uitval": 2.0}))
    for s in STEDEN:
        o = {"galm": 2.6, "rms": -25.0, "uitval": 2.0}
        if s["naam"] in DOF:
            o.update(galm=3.6, rms=-27.0, dof=DOF[s["naam"]])
        l.append(("stad", s["naam"], (lambda s=s: _gebied(s)), o))
    for s in BAZEN:
        l.append(("baas", s["naam"], (lambda s=s: _baas(s)), {"lus": True, "galm": 1.8, "rms": -21.0, "helder": 6500}))
        l.append(("baas", s["naam"] + "_fase", (lambda s=s: _baas(s, fase=True)),
                  {"lus": True, "galm": 1.8, "rms": -20.0, "helder": 7000, "kwaliteit": 0.8}))
        l.append(("fanfare", s["naam"], (lambda s=s: _fanfare(s)), {"galm": 2.2, "rms": -21.0, "uitval": 0.6, "kwaliteit": 0.6}))
    for f in STINGERS:
        l.append(("stinger", f.__name__.replace("stinger_", ""), f, {"galm": 2.6, "rms": -21.0, "uitval": 0.5, "kwaliteit": 0.5}))
    return l
