"""
Z8-leven: the music of zone 8, Het Ridderrijk (BOUWPLAN 1.6 + 12.14): a tournament land of four castles shaped like animals, sweet,
brave and a bit silly. Recorders, lute (guitar), harp, dulcimer, little drums, horns; every castle has its own sound:

  Hert     the quiet order in the wood: pan flute, soft horn, harp, hardly any drum
  Zwaan    the rhyming order on the lake: a ballet waltz, harp, celesta, violin
  Beer     the fat order by the sea: tuba oompah, accordion, bassoon, a shanty
  Das      the proper order on wheels: harpsichord minuet and a drill drum, everything exactly on the beat (too exactly)
  Veld     the tournament: trumpet, piccolo, marching drums
  Driesprong  the village: recorder, lute, pizzicato

The LEITMOTIF of the zone is HET RIDDERLIED (4 bars of 4/4, see RidderStuk): a knight's tune that goes up bravely and sits down to eat.
It is the tournament tune, it is in Driesprong, in the film and in the last phase of Ridder Brie (one honest violin).

Pieces (group/name -> sounds/vadsrijk/muziek/<group>/<name>.ogg):
  gebied/  ridder_velden (+ _nacht), ridder_hertenbos, ridder_kust, ridder_kroonheuvel, ridder_jachtbos, ridder_dassenland
  stad/    z8_hert_1/2, z8_zwaan_1/2, z8_beer_1/2, z8_das_1/2, z8_veld_1/2, z8_driesprong_1/2
  baas/    reus, draak (field); deurwachters, kruimels, harnas (dungeon); stempel, streng, brie (raid), each + _fase;
           brie_vals (phase 2: out of tune), ridder_galop (raid stop 1, not a boss)
  fanfare/ the same 8
  film/    ridder_finale (the finale film, 105 s, written to the film's clock: Z8Films.finale)
  stinger/ ridderslag
"""
import random

from componist import Stuk
from vormen import baas, fanfare, gebied


def _g(**k):
    d = {"gain": 0.8, "galm": 0.45}
    d.update(k)
    return d


class RidderStuk(Stuk):
    """A Stuk whose leitmotif is Het Ridderlied (same 4-bar 4/4 shape as the Vadsrijk motif)."""
    LEIDMOTIEF = [
        (0, 0, 1, 0), (0, 1, .5, 0), (0, 1.5, .5, 1), (0, 2, 1, 2), (0, 3, 1, 4),
        (1, 0, 1.5, 5), (1, 1.5, .5, 4), (1, 2, 1, 2), (1, 3, 1, 4),
        (2, 0, .5, 3), (2, .5, .5, 2), (2, 1, 1, 1), (2, 2, .5, 3), (2, 2.5, .5, 2), (2, 3, 1, 1),
        (3, 0, 1, -3), (3, 1, 1, 1), (3, 2, 2, 0),
    ]
    LEIDMOTIEF_AKKOORDEN = "1 4,1 2m,5 5,1"


# ------------------------------------------------------------------------------------------------ percussion (GM kit keys)
TIK, TAK, TRIANGEL, HAT, OPENHAT, KICK, SNARE, KLAP, BEL, TAMB = 76, 77, 81, 42, 46, 36, 38, 39, 53, 54
TOM_L, TOM_M, TOM_H, BEKKEN = 41, 45, 48, 49


def _zacht(patroon, f):
    return [(b, k, int(v * f)) for b, k, v in patroon]


TROM = [(0, TOM_L, 50), (1, TAMB, 30), (1.5, TOM_M, 34), (2, TOM_L, 46), (3, TAMB, 32), (3.5, TOM_M, 30)]              # a little hand drum
TROM3 = [(0, TOM_L, 48), (1, TAMB, 28), (2, TAMB, 28)]
MARS = [(0, KICK, 58), (0, SNARE, 46), (0.5, SNARE, 28), (0.75, SNARE, 28), (1, SNARE, 46), (2, KICK, 56), (2, SNARE, 44),
        (2.5, SNARE, 30), (3, SNARE, 46), (3.5, SNARE, 34), (3.75, SNARE, 34)]
NET = [(0, SNARE, 40), (1, SNARE, 40), (2, SNARE, 40), (3, SNARE, 40), (3.5, SNARE, 30)]                                # the Das: too exact
WALS = [(0, KICK, 50), (1, TRIANGEL, 24), (2, TRIANGEL, 24)]
HOEF = [(0, TIK, 46), (0.5, TAK, 34), (0.75, TAK, 40), (1, TIK, 44), (1.5, TAK, 34), (1.75, TAK, 40),
        (2, TIK, 46), (2.5, TAK, 34), (2.75, TAK, 40), (3, TIK, 44), (3.5, TAK, 34), (3.75, TAK, 40)]
SLAG = [(0, KICK, 78), (0.5, HAT, 36), (1, SNARE, 60), (1.5, HAT, 36), (2, KICK, 72), (2.5, KICK, 48), (3, SNARE, 62), (3.5, OPENHAT, 40)]
SLAG_ZWAAR = SLAG + [(0.75, HAT, 32), (1.75, HAT, 32), (2.75, HAT, 32), (3.75, SNARE, 44)]
STAMP = [(0, KICK, 86), (0, TOM_L, 70), (1, KLAP, 44), (2, KICK, 82), (2, TOM_L, 66), (3, KLAP, 48), (3.5, KLAP, 36)]
TAIKO = [(0, 45, 76), (1, 45, 50), (2, 45, 70), (2.5, 45, 48), (3, 50, 60)]


def _fase(drie=False, extra=None):
    """The zone-8 last phase: full drums, timpani, a string tremolo figure and a small choir."""
    l = [("slag", "slagwerk", SLAG_ZWAAR if not drie else [(0, KICK, 78), (0.5, HAT, 38), (1, SNARE, 62), (1.5, HAT, 38), (2, SNARE, 58),
                                                            (2.5, OPENHAT, 42)], _g(gain=0.6, galm=0.2)),
         ("slag", "pauk", [(0, 41, 62), (2, 36, 56)] if drie else [(0, 41, 64), (2, 36, 58), (3.5, 36, 50)], _g(gain=0.6, galm=0.3)),
         ("ostinato", "tremolo", 67, 48, _g(gain=0.45, galm=0.4, figuur=(0, 7, 12) if drie else (0, 7, 12, 7), stap=0.25)),
         ("pad", "koor", 62, 52, _g(gain=0.5, galm=0.5, n=4))]
    return l + (extra or [])


# ------------------------------------------------------------------------------------------------------------- area themes
GEBIEDEN = [
    # De Velden (74-82): corn, hills, banners. A walking tune on the recorder, lute and a little drum; the Ridderlied in B.
    dict(naam="ridder_velden", toon="G", modus="majeur", bpm=96, maat=4, seed=8101, leidmotief="B", klasse=RidderStuk,
         A="1 4 1 5 | 6m 4 5 1", B="",
         melodie=("blokfluit", 72, 88, 70), melodie2=("hakkebord", 67, 84, 70), melodieB=("fluit", 72, 88, 70),
         begeleiding=[("arp", "gitaar", 55, 0.5, "golf", 46, _g()), ("bas", "contrabas", 43, "kwint", 46, _g(gain=0.6)),
                      ("slag", "slagwerk", _zacht(TROM, 0.6), _g(gain=0.32, galm=0.25))],
         vol=[("pad", "strijkers", 60, 34, _g(gain=0.45)), ("tegen", "hoorn", 55, 36, _g(gain=0.4))],
         intro=[("arp", "gitaar", 55, 0.5, "golf", 42, _g())], echo=("hakkebord", 0.75, 0.3, 12)),
    dict(naam="ridder_velden_nacht", toon="E", modus="dorisch", bpm=64, maat=4, seed=8102, rustig=True, kort=True,
         A="1 4 7 1 | 1 4 5m 1", B="4 1 7 7 | 4 2m 5m 5m",
         melodie=("ocarina", 67, 84, 62), melodie2=("harp", 64, 83, 64), melodieB=("vibrafoon", 67, 84, 58),
         begeleiding=[("arp", "harp", 52, 1.0, "op", 40, _g(gain=0.7)), ("pad", "warmpad", 57, 30, _g(gain=0.4)),
                      ("bas", "contrabas", 40, "heel", 40, _g(gain=0.5))],
         intro=[("arp", "harp", 52, 1.0, "op", 36, _g(gain=0.7))], echo=("ocarina", 1.0, 0.35, 0)),
    # Het Hertenbos (74-76): a quiet, thick wood; somebody hums with his mouth shut.
    dict(naam="ridder_hertenbos", toon="A", modus="dorisch", bpm=74, maat=4, seed=8103, rustig=True,
         A="1 7 4 1 | 1 4 7 1", B="4 1 7 5m | 4 7 1 1",
         melodie=("panfluit", 69, 86, 70), melodie2=("klarinet", 62, 79, 64), melodieB=("hoornsolo", 57, 74, 60),
         begeleiding=[("arp", "harp", 57, 0.5, "golf", 42, _g()), ("pad", "oohs", 57, 34, _g(gain=0.4)),
                      ("bas", "contrabas", 45, "heel", 44, _g(gain=0.55))],
         vol=[("arp", "kalimba", 76, 1.0, "neer", 30, _g(gain=0.3))],
         intro=[("pad", "oohs", 57, 32, _g(gain=0.4))], echo=("panfluit", 0.75, 0.35, 0)),
    # De kust (76-78): gulls, the bear by the sea.
    dict(naam="ridder_kust", toon="D", modus="mixo", bpm=92, maat=3, seed=8104,
         A="1 7 1 4 | 1 7 4 1", B="4 4 1 1 | 7 4 5 5",
         melodie=("accordeon", 62, 79, 66), melodie2=("fluitje", 74, 91, 60), melodieB=("viool", 64, 81, 64),
         begeleiding=[("wals", "gitaar", 57, 42, _g()), ("bas", "contrabas", 38, "wals", 48, _g(gain=0.6)),
                      ("slag", "slagwerk", _zacht(TROM3, 0.6), _g(gain=0.3))],
         vol=[("pad", "strijkers", 57, 32, _g(gain=0.4))], intro=[("wals", "gitaar", 57, 38, _g())]),
    # De Kroonheuvel (78-80): a ruin, four empty shields, a song nobody remembers the end of.
    dict(naam="ridder_kroonheuvel", toon="C", modus="mineur", bpm=66, maat=4, seed=8105, rustig=True, kort=True, leidmotief="B",
         klasse=RidderStuk, A="1 6 3 7 | 1 4 6 5m", B="",
         melodie=("cello", 48, 65, 66), melodie2=("hobo", 62, 79, 62), melodieB=("speeldoos", 72, 88, 60),
         begeleiding=[("arp", "harp", 55, 1.0, "op", 40, _g(gain=0.7)), ("pad", "strijkers", 55, 34, _g(gain=0.45)),
                      ("slag", "buisklok", [(0, 60, 20)], _g(gain=0.22, galm=0.7))],
         intro=[("pad", "strijkers", 55, 30, _g(gain=0.45))]),
    # Het Jachtbos (78-80): red coats, a horn that only ever finds cake.
    dict(naam="ridder_jachtbos", toon="F", modus="majeur", bpm=104, maat=3, seed=8106,
         A="1 1 4 5 | 1 4 5 1", B="6m 4 1 5 | 2m 4 5 5",
         melodie=("hoornsolo", 58, 74, 74), melodie2=("hobo", 65, 81, 68), melodieB=("fagot", 50, 67, 70),
         begeleiding=[("bas", "pizz", 41, "wals", 52, _g(gain=0.7)), ("wals", "pizz", 60, 42, _g(gain=0.6)),
                      ("slag", "slagwerk", [(0, TIK, 36), (1.5, TAK, 26), (2, TAK, 26)], _g(gain=0.3))],
         vol=[("pad", "strijkers", 60, 32, _g(gain=0.4))], intro=[("bas", "pizz", 41, "wals", 46, _g(gain=0.7))],
         echo=("hoornsolo", 1.5, 0.3, 0)),
    # Het Dassenland (80-82): clipped hedges, ruled lawns. Nothing is wrong here. Nothing at all.
    dict(naam="ridder_dassenland", toon="D", modus="harm", bpm=88, maat=4, seed=8107,
         A="1 4 5M 1 | 1 6 4 5M", B="6 3 4 1 | 6 4 5M 5M",
         melodie=("klavecimbel", 62, 81, 62), melodie2=("klarinet", 62, 79, 64), melodieB=("fagot", 50, 67, 66),
         begeleiding=[("bas", "pizz", 38, "kwart", 48, _g(gain=0.65)), ("ostinato", "pizz", 62, 34, _g(gain=0.4, figuur=(0, 7, 12, 7), stap=0.5)),
                      ("slag", "slagwerk", _zacht(NET, 0.6), _g(gain=0.3, galm=0.2))],
         vol=[("pad", "strijkers", 57, 32, _g(gain=0.4))], intro=[("slag", "slagwerk", _zacht(NET, 0.6), _g(gain=0.3, galm=0.2))]),
]

# ------------------------------------------------------------------------------------------------------------- town tunes
STEDEN = [
    # De Hertenburcht: whisper.
    dict(naam="z8_hert_1", toon="D", modus="dorisch", bpm=70, maat=4, seed=8201, rustig=True, kort=True,
         A="1 4 1 7 | 1 4 5m 1", B="4 7 1 1 | 4 5m 7 1",
         melodie=("panfluit", 67, 84, 62), melodie2=("harp", 62, 81, 64), melodieB=("klarinet", 62, 77, 58),
         begeleiding=[("arp", "harp", 50, 0.5, "golf", 38, _g(gain=0.7)), ("pad", "oohs", 57, 30, _g(gain=0.35)),
                      ("bas", "contrabas", 38, "heel", 40, _g(gain=0.5))],
         intro=[("arp", "harp", 50, 0.5, "golf", 34, _g(gain=0.7))], echo=("panfluit", 1.0, 0.3, 0)),
    dict(naam="z8_hert_2", toon="G", modus="dorisch", bpm=78, maat=3, seed=8202, rustig=True, kort=True,
         A="1 4 7 1 | 1 7 4 1", B="4 4 1 1 | 7 5m 4 4",
         melodie=("ocarina", 67, 84, 60), melodie2=("kalimba", 67, 84, 64), melodieB=("hoornsolo", 55, 72, 52),
         begeleiding=[("wals", "harp", 59, 36, _g(gain=0.6)), ("bas", "pizz", 43, "wals", 42, _g(gain=0.55)),
                      ("pad", "warmpad", 55, 28, _g(gain=0.35))],
         intro=[("wals", "harp", 59, 34, _g(gain=0.6))]),
    # Het Zwanenslot: the ballet and the poem.
    dict(naam="z8_zwaan_1", toon="A", modus="majeur", bpm=112, maat=3, seed=8211,
         A="1 5 6m 3m | 4 1 2m 5", B="4 5 3m 6m | 2m 5 1 1",
         melodie=("fluit", 72, 90, 70), melodie2=("viool", 69, 86, 68), melodieB=("celesta", 74, 93, 64),
         begeleiding=[("wals", "strijkers", 61, 40, _g(gain=0.55)), ("bas", "contrabas", 45, "wals", 46, _g(gain=0.6)),
                      ("arp", "harp", 64, 0.5, "golf", 38, _g(gain=0.55))],
         vol=[("slag", "slagwerk", _zacht(WALS, 0.5), _g(gain=0.25)), ("arp", "glocken", 85, 1.0, "op", 26, _g(gain=0.25))],
         intro=[("arp", "harp", 64, 0.5, "golf", 36, _g(gain=0.55))]),
    dict(naam="z8_zwaan_2", toon="E", modus="majeur", bpm=72, maat=4, seed=8212, rustig=True, kort=True,
         A="1 3m 4 1 | 6m 4 2m 5", B="4 1 2m 6m | 4 5 1 1",
         melodie=("viool", 64, 83, 64), melodie2=("cello", 52, 69, 62), melodieB=("hobo", 64, 81, 60),
         begeleiding=[("arp", "harp", 52, 0.5, "golf", 42, _g()), ("pad", "strijkers", 59, 30, _g(gain=0.4)),
                      ("bas", "contrabas", 40, "heel", 40, _g(gain=0.5))],
         intro=[("arp", "harp", 52, 0.5, "golf", 38, _g())]),
    # De Berenburcht: soup for two hundred.
    dict(naam="z8_beer_1", toon="Bb", modus="majeur", bpm=112, maat=4, seed=8221,
         A="1 1 5 1 | 4 1 5 1", B="4 1 4 5 | 6m 2m 5 1",
         melodie=("accordeon", 65, 82, 76), melodie2=("fagot", 50, 67, 76), melodieB=("trombone", 53, 70, 70),
         begeleiding=[("bas", "tuba", 34, "kwart", 60, _g(gain=0.75)), ("wals", "accordeon", 60, 42, _g(gain=0.45)),
                      ("slag", "slagwerk", _zacht(STAMP, 0.55), _g(gain=0.36, galm=0.2))],
         vol=[("tegen", "klarinet", 62, 44, _g(gain=0.45))], intro=[("bas", "tuba", 34, "kwart", 56, _g(gain=0.75))],
         verdubbel=("hakkebord", 12, 0, 40, 0.35, 0.4)),
    dict(naam="z8_beer_2", toon="F", modus="mixo", bpm=126, maat=3, seed=8222,
         A="1 1 7 1 | 4 1 7 1", B="4 4 1 1 | 7 4 5 1",
         melodie=("fluitje", 72, 89, 66), melodie2=("accordeon", 62, 79, 72), melodieB=("viool", 64, 81, 70),
         begeleiding=[("bas", "tuba", 41, "wals", 56, _g(gain=0.7)), ("wals", "banjo", 60, 40, _g(gain=0.45)),
                      ("slag", "slagwerk", _zacht(TROM3, 0.8), _g(gain=0.32))],
         vol=[("pad", "strijkers", 60, 30, _g(gain=0.35))], intro=[("wals", "banjo", 60, 36, _g(gain=0.45))]),
    # De Dassenburcht: proper. So proper that a drawer is being shut somewhere on every beat.
    dict(naam="z8_das_1", toon="C", modus="majeur", bpm=100, maat=4, seed=8231,
         A="1 5 1 4 | 2m 5 1 5", B="5 1 2m 6m | 4 5 1 1",
         melodie=("klavecimbel", 64, 83, 70), melodie2=("hobo", 64, 81, 66), melodieB=("fagot", 48, 65, 70),
         begeleiding=[("bas", "pizz", 36, "kwart", 50, _g(gain=0.7)), ("ostinato", "klavecimbel", 60, 36, _g(gain=0.35, figuur=(0, 7, 4, 7), stap=0.5)),
                      ("slag", "slagwerk", _zacht(NET, 0.7), _g(gain=0.3, galm=0.15))],
         vol=[("slag", "slagwerk", [(0, TRIANGEL, 24)], _g(gain=0.25))],
         intro=[("slag", "slagwerk", _zacht(NET, 0.7), _g(gain=0.3, galm=0.15))]),
    dict(naam="z8_das_2", toon="G", modus="majeur", bpm=118, maat=3, seed=8232,
         A="1 5 1 5 | 4 1 5 1", B="6m 2m 5 1 | 4 1 5 5",
         melodie=("viool", 67, 84, 66), melodie2=("klavecimbel", 67, 84, 66), melodieB=("klarinet", 62, 79, 64),
         begeleiding=[("wals", "klavecimbel", 59, 38, _g(gain=0.45)), ("bas", "cello", 43, "wals", 48, _g(gain=0.55)),
                      ("slag", "slagwerk", [(0, SNARE, 26), (1, TIK, 22), (2, TIK, 22)], _g(gain=0.28))],
         intro=[("wals", "klavecimbel", 59, 34, _g(gain=0.45))]),
    # Het toernooiveld: the Ridderlied as a march.
    dict(naam="z8_veld_1", toon="D", modus="majeur", bpm=112, maat=4, seed=8241, leidmotief="A", klasse=RidderStuk,
         A="", B="4 1 2m 5 | 4 1 5 1",
         melodie=("trompet", 62, 79, 78), melodie2=("piccolo", 74, 91, 68), melodieB=("hoorn", 57, 74, 76),
         begeleiding=[("bas", "tuba", 38, "kwart", 54, _g(gain=0.7)), ("slag", "slagwerk", _zacht(MARS, 0.75), _g(gain=0.36, galm=0.25)),
                      ("pad", "koper", 57, 34, _g(gain=0.35))],
         vol=[("arp", "glocken", 79, 0.5, "op", 30, _g(gain=0.3)), ("tegen", "klarinet", 62, 42, _g(gain=0.45))],
         intro=[("slag", "slagwerk", _zacht(MARS, 0.75), _g(gain=0.36, galm=0.25))]),
    dict(naam="z8_veld_2", toon="G", modus="mixo", bpm=120, maat=4, seed=8242,
         A="1 7 4 1 | 1 7 4 5", B="4 1 7 1 | 4 4 5 5",
         melodie=("blokfluit", 72, 89, 74), melodie2=("accordeon", 64, 81, 72), melodieB=("hakkebord", 67, 86, 74),
         begeleiding=[("wals", "gitaar", 59, 42, _g()), ("bas", "pizz", 43, "kwart", 52, _g(gain=0.7)),
                      ("slag", "slagwerk", _zacht(TROM, 0.9), _g(gain=0.34))],
         vol=[("arp", "xylofoon", 79, 0.5, "golf", 28, _g(gain=0.25))], intro=[("slag", "slagwerk", _zacht(TROM, 0.9), _g(gain=0.34))]),
    # De Driesprong: home.
    dict(naam="z8_driesprong_1", toon="F", modus="majeur", bpm=88, maat=4, seed=8251, leidmotief="A", klasse=RidderStuk,
         A="", B="4 1 6m 5 | 2m 4 5 1",
         melodie=("blokfluit", 70, 87, 68), melodie2=("hakkebord", 65, 84, 70), melodieB=("viool", 65, 82, 64),
         begeleiding=[("arp", "gitaar", 53, 0.5, "golf", 46, _g()), ("bas", "contrabas", 41, "kwint", 44, _g(gain=0.6)),
                      ("slag", "slagwerk", _zacht(TROM, 0.45), _g(gain=0.28))],
         vol=[("pad", "strijkers", 60, 30, _g(gain=0.4))], intro=[("arp", "gitaar", 53, 0.5, "golf", 42, _g())]),
    dict(naam="z8_driesprong_2", toon="C", modus="majeur", bpm=100, maat=3, seed=8252, kort=True,
         A="1 4 5 1 | 6m 4 5 1", B="4 1 2m 5 | 4 1 5 1",
         melodie=("mandoline", 67, 84, 68), melodie2=("ocarina", 69, 86, 64), melodieB=("klarinet", 62, 79, 64),
         begeleiding=[("wals", "gitaar", 57, 40, _g()), ("bas", "pizz", 36, "wals", 48, _g(gain=0.65)),
                      ("slag", "slagwerk", _zacht(TROM3, 0.5), _g(gain=0.28))],
         intro=[("wals", "gitaar", 57, 36, _g())]),
]

# ------------------------------------------------------------------------------------------------------------- boss themes
BAZEN = [
    # De Roestige Reus (a statue of 13 blocks, very polite, very stiff): a slow creaking march, tuba and bassoon
    dict(naam="reus", toon="C", modus="mixo", bpm=96, maat=4, seed=8301,
         A="1 7 4 1 | 1 4 7 1", B="4 4 1 1 | 7 2m 5 5",
         melodie=("tuba", 41, 58, 88), melodie2=("fagot", 48, 65, 84),
         begeleiding=[("slag", "slagwerk", STAMP, _g(gain=0.65, galm=0.3)), ("bas", "contrabas", 36, "kwart", 60, _g(gain=0.8)),
                      ("slag", "buisklok", [(0, 48, 34), (2, 55, 24)], _g(gain=0.35, galm=0.5))],
         vol=[("pad", "koper", 55, 42, _g(gain=0.45)), ("ostinato", "marimba", 60, 44, _g(gain=0.45, figuur=(0, 7, 12, 7), stap=0.5))],
         verdubbel=("hoorn", 12, 0, 60, 0.55, 0.35), fase=_fase(extra=[("slag", "taiko", TAIKO, _g(gain=0.6))]),
         fanfare=dict(lead="hoorn", koper="tuba", glans="klokken")),
    # De Draak met Heimwee: a big lullaby in the dark, horn and choir; the last phase = the song she had forgotten
    dict(naam="draak", toon="E", modus="mineur", bpm=104, maat=3, seed=8302,
         A="1 6 3 7 | 1 4 6 5M", B="6 7 1 1 | 4 6 5M 5M",
         melodie=("hoorn", 55, 72, 88), melodie2=("ocarina", 67, 84, 84),
         begeleiding=[("bas", "contrabas", 40, "wals", 60, _g(gain=0.8)), ("wals", "cello", 55, 48, _g(gain=0.55)),
                      ("slag", "taiko", [(0, 45, 70), (1.5, 45, 40), (2, 50, 48)], _g(gain=0.65))],
         vol=[("pad", "koor", 59, 46, _g(gain=0.5)), ("arp", "harp", 64, 0.5, "golf", 44, _g(gain=0.45))],
         verdubbel=("viool", 12, 0, 52, 0.5, 0.45), fase=_fase(drie=True, extra=[("arp", "celesta", 81, 0.5, "golf", 40, _g(gain=0.35, galm=0.6))]),
         fanfare=dict(lead="ocarina", glans="celesta", zacht=True, bpm=96)),
    # ---- dungeon: De Kroonruine
    # De Deurwachters (who may go first?): call and answer, two bassoons and a clock
    dict(naam="deurwachters", toon="G", modus="mineur", bpm=112, maat=4, seed=8311,
         A="1 1 4 4 | 1 6 4 5M", B="6 3 7 1 | 4 6 5M 5M",
         melodie=("fagot", 48, 65, 88), melodie2=("klarinet", 62, 79, 84),
         begeleiding=[("bas", "pizz", 43, "kwart", 58, _g(gain=0.75)), ("slag", "slagwerk", SLAG, _g(gain=0.55, galm=0.25)),
                      ("ostinato", "pizz", 55, 50, _g(gain=0.6, figuur=(0, 12, 7, 12), stap=0.5))],
         vol=[("pad", "strijkers", 55, 42, _g(gain=0.45)), ("slag", "pauk", [(0, 43, 48)], _g(gain=0.5))],
         verdubbel=("hobo", 12, 0, 50, 0.45, 0.35), fase=_fase(),
         fanfare=dict(lead="klarinet", glans="glocken")),
    # De Kruimelwacht: a swarm of crumbs in armour; xylophone and piccolo
    dict(naam="kruimels", toon="D", modus="dorisch", bpm=136, maat=4, seed=8312,
         A="1 7 1 4 | 1 7 4 1", B="4 4 7 7 | 4 7 5m 5m",
         melodie=("xylofoon", 69, 88, 84), melodie2=("piccolo", 74, 91, 78),
         begeleiding=[("ostinato", "pizz", 50, 56, _g(figuur=(0, 7, 12, 7, 10, 7, 12, 7), stap=0.25)), ("bas", "contrabas", 38, "kwint", 58, _g(gain=0.75)),
                      ("slag", "slagwerk", _zacht(SLAG, 0.9), _g(gain=0.55, galm=0.2))],
         vol=[("pad", "strijkers", 62, 40, _g(gain=0.4)), ("slag", "taiko", TAIKO, _g(gain=0.5))],
         verdubbel=("marimba", -12, 0, 60, 0.5, 0.3), fase=_fase(),
         fanfare=dict(lead="xylofoon", glans="glocken")),
    # Het Lege Harnas (wants only to sit at a table with somebody): a lonely waltz for an armour, then the whole table sings
    dict(naam="harnas", toon="D", modus="harm", bpm=108, maat=3, seed=8313, klasse=RidderStuk,
         A="1 6 4 5M | 1 4 2d 5M", B="6 3 4 1 | 6 4 5M 5M",
         melodie=("cello", 50, 67, 88), melodie2=("viool", 64, 81, 84),
         begeleiding=[("bas", "contrabas", 38, "wals", 58, _g(gain=0.75)), ("wals", "klavecimbel", 62, 44, _g(gain=0.5)),
                      ("slag", "slagwerk", [(0, KICK, 66), (1, HAT, 34), (2, SNARE, 46)], _g(gain=0.55, galm=0.25)),
                      ("slag", "buisklok", [(0, 62, 30)], _g(gain=0.3, galm=0.6))],
         vol=[("pad", "koor", 57, 44, _g(gain=0.5)), ("arp", "harp", 62, 0.5, "golf", 42, _g(gain=0.45))],
         verdubbel=("hoorn", 12, 0, 54, 0.5, 0.45), fase=_fase(drie=True), fase_dubbel=("koper", 12, 0, 56, 0.5, 0.4),
         fanfare=dict(lead="viool", glans="celesta", zacht=True, bpm=100)),
    # ---- raid: De Rijdende Burcht
    # 1. De Grote Stempel: a stamping march; every eighth beat is a KLANG (klang())
    dict(naam="stempel", toon="A", modus="harm", bpm=116, maat=4, seed=8331,
         A="1 1 4 5M | 1 6 4 5M", B="4 4 1 1 | 6 2d 5M 5M",
         melodie=("trombone", 52, 69, 90), melodie2=("klavecimbel", 64, 83, 84),
         begeleiding=[("slag", "slagwerk", STAMP, _g(gain=0.7, galm=0.2)), ("bas", "tuba", 33, "kwart", 62, _g(gain=0.8)),
                      ("ostinato", "pizz", 57, 54, _g(figuur=(0, 0, 7, 0, 8, 0, 7, 0), stap=0.5))],
         vol=[("pad", "koper", 57, 44, _g(gain=0.45)), ("slag", "pauk", [(0, 45, 52), (2, 40, 46)], _g(gain=0.5))],
         verdubbel=("hoorn", 12, 0, 56, 0.5, 0.35), fase=_fase(),
         fanfare=dict(lead="trombone", koper="tuba", glans="glocken")),
    # 2. Opperridder Streng, the roar: a drill song, far too loud; his last phase = the same tune on one soft flute (streng_zacht)
    dict(naam="streng", toon="Bb", modus="mixo", bpm=124, maat=4, seed=8332,
         A="1 1 7 1 | 4 1 7 1", B="4 4 1 1 | 7 2m 5 5",
         melodie=("koper", 58, 75, 98), melodie2=("trompet", 65, 82, 96),
         begeleiding=[("slag", "slagwerk", MARS + [(0, BEKKEN, 40)], _g(gain=0.75, galm=0.2)), ("bas", "tuba", 34, "kwart", 68, _g(gain=0.85)),
                      ("slag", "pauk", [(0, 46, 66), (1, 41, 50), (2, 46, 62), (3, 41, 56)], _g(gain=0.65, galm=0.3))],
         vol=[("tegen", "trombone", 50, 60, _g(gain=0.6)), ("arp", "piccolo", 82, 0.5, "op", 46, _g(gain=0.35))],
         verdubbel=("trombone", -12, 0, 70, 0.6, 0.3),
         fanfare=dict(lead="fluit", glans="celesta", zacht=True, bpm=92)),
    # 3. Ridder Brie von Bluf: a fanfare that boasts; phase 2 out of tune (brie_vals); phase 3 one honest violin (brie_viool)
    dict(naam="brie", toon="F", modus="majeur", bpm=132, maat=4, seed=8333, klasse=RidderStuk,
         A="1 5 6m 4 | 1 4 5 1", B="1 4,1 2m,5 5,1 | 1 4,1 2m,5 5,1",
         melodie=("trompet", 65, 84, 94), melodie2=("koper", 65, 82, 92),
         begeleiding=[("bas", "tuba", 41, "kwart", 64, _g(gain=0.8)), ("slag", "slagwerk", MARS + [(0, BEKKEN, 36)], _g(gain=0.65, galm=0.2)),
                      ("ostinato", "snelstrijk", 65, 50, _g(gain=0.5, figuur=(0, 7, 12, 7), stap=0.25))],
         vol=[("arp", "glocken", 84, 0.25, "golf", 40, _g(gain=0.35)), ("pad", "koper", 60, 46, _g(gain=0.45)),
              ("slag", "pauk", [(0, 41, 58), (2, 36, 50)], _g(gain=0.55))],
         verdubbel=("piccolo", 12, 0, 46, 0.4, 0.3),
         fanfare=dict(lead="viool", glans="harp", zacht=True, bpm=88)),
]


# ------------------------------------------------------------------------------------------------------------- post-passes
def klang(st):
    """De Grote Stempel: a KLANG on every eighth beat (a chinese cymbal, a low bell and an anvil-like dulcimer)."""
    st.spoor("klang_bel", "buisklok", 0.7, 0.5)
    st.spoor("klang_bekken", "slagwerk", 0.5, 0.5)
    st.spoor("klang_staal", "hakkebord", 0.6, 0.4)
    eind = max(s for _, _, _, l in st.sporen.values() for s, *_ in l)
    t = 7.0
    while t < eind:
        st.noot("klang_bel", t, 2, 45, 96)
        st.noot("klang_bekken", t, 1, 52, 78)
        for k in (57, 58, 64):
            st.noot("klang_staal", t, 0.5, k, 88)
        t += 8
    return st


def alleen(st, houd, instr, vel, extra=(), gain=1.0):
    """Only the melody tracks stay (on one instrument), plus a few soft tracks: the 'quiet' last phase of Streng and Brie."""
    uit = {}
    for naam, (ins, g, w, noten) in st.sporen.items():
        if naam in houd:
            uit[naam] = [instr, gain, 0.6, [(s, d, k, max(30, min(80, int(v * vel)))) for s, d, k, v in noten]]
        elif naam in extra:
            uit[naam] = [ins, g * 0.5, 0.6, [(s, d, k, int(v * 0.5)) for s, d, k, v in noten]]
    st.sporen = uit
    return st


def vals(st, seed):
    """Brie's phase 2: the same fanfare, but every third note lands a half step beside it and a bit late."""
    r = random.Random(seed)
    for naam, sp in st.sporen.items():
        if naam.startswith(("melodie_", "dubbel_")):
            sp[3][:] = [(s + (r.choice((0, 0, 0.06)) if r.random() < .5 else 0), d, k + (r.choice((-1, 1)) if r.random() < .34 else 0), v)
                        for s, d, k, v in sp[3]]
        elif "tuba" in naam:
            sp[3][:] = [(s, d, k + (1 if r.random() < .15 else 0), v) for s, d, k, v in sp[3]]
    return st


def _gebied(s):
    s.setdefault("klasse", Stuk)
    return gebied(s)


def _harp(st):
    """One soft harp note per chord, to the very last bar (both loops of a boss must be exactly as long)."""
    st.spoor("harp", "harp", 0.45, 0.6)
    for a, e, _pcs, root in st.akkoorden:
        st.noot("harp", a, (e - a) * 0.95, 48 + root, 40)
        st.noot("harp", a + (e - a) / 2, (e - a) * 0.45, 60 + root, 32)
    return st


def _baas(s, fase=False):
    s = dict(s)
    s.setdefault("klasse", Stuk)
    if fase and s["naam"] == "streng":
        return _harp(alleen(baas(s), ("melodie_koper", "melodie_trompet"), "fluit", 0.62, gain=0.95))
    if fase and s["naam"] == "brie":
        return _harp(alleen(baas(s), ("melodie_trompet", "melodie_koper"), "viool", 0.75, gain=1.0))
    st = baas(s, fase=fase)
    if s["naam"] == "stempel":
        klang(st)
    return st


def _brie_vals():
    s = dict(next(b for b in BAZEN if b["naam"] == "brie"))
    return vals(baas(s), 88)


def _fanfare(s):
    s = dict(s)
    s.setdefault("klasse", Stuk)
    return fanfare(s)


# the gallop of the raid's first stop: a loop in the boss form, no boss
GALOP = dict(naam="ridder_galop", toon="D", modus="dorisch", bpm=150, maat=4, seed=8341, klasse=RidderStuk,
             A="1 7 1 4 | 1 7 4 1", B="4 4 7 1 | 4 7 5m 5m",
             melodie=("hoorn", 57, 74, 88), melodie2=("trompet", 62, 81, 86),
             begeleiding=[("slag", "slagwerk", HOEF + [(0, KICK, 66), (2, KICK, 60), (1, SNARE, 44), (3, SNARE, 46)], _g(gain=0.6, galm=0.2)),
                          ("ostinato", "snelstrijk", 62, 58, _g(gain=0.6, figuur=(0, 0, 7, 0), stap=0.25)),
                          ("bas", "contrabas", 38, "kwart", 62, _g(gain=0.8))],
             vol=[("slag", "taiko", TAIKO, _g(gain=0.6)), ("pad", "koper", 57, 44, _g(gain=0.45))],
             verdubbel=("piccolo", 12, 0, 44, 0.4, 0.3))


# ------------------------------------------------------------------------------------------------------------- film + stinger
# the finale film's clock in ticks (Z8Films.finale; Z8LevenGameTests compares the moments with the film)
FINALE = dict(rit1=205, bluf1=370, rit2=468, bluf2=623, rit3=721, bluf3=876, samen=994, pop=1082, uilke=1126, brie=1312, streng=1493, wielen=1672,
              rem=1823, hendel=1847, terug=1965, eind=2105)


def film_finale():
    """120 bpm: a beat is 10 ticks. March, three rides, the knabbel, POP (silence), the sad little truth, the wheels, the escape."""
    st = RidderStuk("ridder_finale", "D", "majeur", 120, 4, seed=8401)
    st.zet_akkoorden(0, " ".join(["1"] * 54))
    F = {k: v / 10 for k, v in FINALE.items()}
    for naam, ins, g, w in (("trp", "trompet", 0.8, 0.45), ("hrn", "hoorn", 0.75, 0.5), ("tuba", "tuba", 0.75, 0.3), ("trom", "slagwerk", 0.5, 0.25),
                            ("str", "snelstrijk", 0.55, 0.35), ("pad", "strijkers", 0.5, 0.5), ("pauk", "pauk", 0.65, 0.35), ("luit", "gitaar", 0.8, 0.4),
                            ("fag", "fagot", 0.85, 0.35), ("viool", "viool", 0.8, 0.55), ("harp", "harp", 0.6, 0.5), ("koper", "koper", 0.75, 0.4),
                            ("bas", "contrabas", 0.75, 0.3), ("pic", "piccolo", 0.5, 0.4), ("bel", "buisklok", 0.5, 0.6), ("taiko", "taiko", 0.7, 0.3)):
        st.spoor(naam, ins, g, w)
    D = [0, 2, 4, 5, 7, 9, 11]

    def lied(spoor, start, rond, vel, schaal=D, rek=1.0, tot=1e9, kort=0.92):
        for bar, beat, dur, g in st.LEIDMOTIEF:
            t = start + (bar * 4 + beat) * rek
            if t >= tot:
                return
            o, d = divmod(g, 7)
            st.noot(spoor, t, min(dur * rek * kort, tot - t), rond + schaal[d] + 12 * o, vel)

    def mars(a, e, vel=44):
        t = a
        while t < e:
            for b, k, v in MARS:
                if t + b < e:
                    st.noot("trom", t + b, 0.2, k, v * vel / 46)
            for b, k in ((0, 38), (1, 45), (2, 38), (3, 45)):
                if t + b < e:
                    st.noot("tuba", t + b, 0.8, k, vel + 12)
            t += 4

    # 0: trumpets, then the march of the knights
    for i, k in enumerate((62, 62, 62, 69, 66, 69, 74)):
        st.noot("trp", [0.5, 1, 1.33, 1.67, 2.67, 3, 3.33][i], 0.3 if i != 3 else 0.9, k, 92)
    mars(4, F["rit1"])
    lied("trp", 4.5, 62, 86, tot=F["rit1"])
    lied("hrn", 4.5, 50, 64, tot=F["rit1"])

    # the three rides: a gallop that climbs a step every time; the lances meet after 35 ticks
    for n, rit in enumerate(("rit1", "rit2", "rit3")):
        a = F[rit]
        grond = 50 + 2 * n
        for i in range(28):
            t = a + i * 0.25
            st.noot("str", t, 0.22, grond + 12 + (0, 0, 7, 0)[i % 4] + (12 if i > 10 else 0), 54 + i)
            st.noot("trom", t, 0.1, TIK if i % 2 == 0 else TAK, 42 + (6 if i % 4 == 0 else 0))
        for b in (0, 1, 2, 3):
            st.noot("bas", a + b, 0.6, grond - 12, 70)
        st.noot("pauk", a + 3.5, 1.5, 38, 96)
        for k in (grond + 12, grond + 16, grond + 19, grond + 24):
            st.noot("koper", a + 3.5, 1.6, k, 84)
        st.noot("trom", a + 3.5, 1, BEKKEN, 64)

    # after every ride: the minstrel's lute, then the boast grows (bassoon to horn to full brass)
    for n, (a, b, e) in enumerate((("rit1", "bluf1", "rit2"), ("rit2", "bluf2", "rit3"), ("rit3", "bluf3", "samen"))):
        t0 = F[a] + 7.5
        for i, g in enumerate((0, 4, 7, 12, 11, 7, 4, 2, 0)):
            if t0 + i * 0.75 < F[b] - 0.3:
                st.noot("luit", t0 + i * 0.75, 0.9, 62 + 2 * n + g, 58)
        t1, t2 = F[b], F[e] - 0.4
        lied(("fag", "hrn", "trp")[n], t1, (50, 57, 62)[n] + 2 * n, 78 + 6 * n, rek=0.62, tot=t2)
        if n == 2:
            lied("koper", t1, 66, 74, rek=0.62, tot=t2)
        mars(t1, t2, 34 + 8 * n)
        # the medal swells: a string tremolo that creeps up
        for i in range(int((t2 - t1) * 4)):
            st.noot("str", t1 + i * 0.25, 0.24, 69 + 2 * n + i // 6, 34 + i // 2)

    # samen: a hush, a drum roll that cannot hold any more
    a, p = F["samen"], F["pop"]
    i, t = 0, a
    while t < p - 0.1:
        st.noot("trom", t, 0.1, SNARE, min(86, 26 + i * 1.6))
        t += 0.125
        i += 1
    for k in (57, 62, 66):
        st.noot("pad", a, p - a - 0.1, k, 40)
    st.noot("pic", a + 4, p - a - 4.1, 93, 44)
    # POP: nothing. Then one lute string.
    st.noot("luit", p + 2.5, 2, 50, 60)
    # the truth: a small honest violin in D minor, very slow; the bassoon does not know what to say
    MIN = [0, 2, 3, 5, 7, 8, 10]
    lied("viool", F["uilke"], 62, 58, schaal=MIN, rek=1.5, tot=F["brie"])
    for j, g in enumerate((50, 46, 43, 45, 50, 46)):
        st.noot("harp", F["uilke"] + j * 3, 2.8, g, 42)
    lied("viool", F["brie"], 57, 62, schaal=MIN, rek=1.4, tot=F["streng"] - 0.5)
    for j, g in enumerate((50, 46, 43, 45, 41, 45)):
        if F["brie"] + j * 3 < F["streng"] - 1:
            for k in (g + 12, g + 19):
                st.noot("pad", F["brie"] + j * 3, 2.9, k, 38)
    # Streng on his belly: a bassoon that tiptoes
    t = F["streng"]
    for j in range(int((F["wielen"] - F["streng"] - 1) / 0.5)):
        st.noot("fag", t + j * 0.5, 0.25, (45, 52, 50, 49, 48, 52, 46, 45)[j % 8], 62)
        if j % 2 == 0:
            st.noot("trom", t + j * 0.5, 0.1, TIK, 26)
    # the wheels: D minor, low, every turn a beat
    a, e = F["wielen"], F["rem"]
    t = a
    while t < e - 0.2:
        st.noot("taiko", t, 0.8, 41, 88)
        st.noot("tuba", t, 0.9, (26, 26, 34, 33)[int((t - a) / 2) % 4] + 12, 84)
        for q in range(4):
            st.noot("str", t + q * 0.25, 0.22, (50, 57, 62, 57)[q] + (int((t - a) / 4)), 60)
        t += 1.2
    for j, k in enumerate((50, 53, 57, 62, 65)):
        st.noot("koper", a + 1 + j * 2.6, 2.4, k, 70 + j * 5)
        st.noot("koper", a + 1 + j * 2.6, 2.4, k + 7, 64 + j * 5)
    # the handbrake: it stops. A bell. A bassoon.
    st.noot("bel", e + 0.4, 3, 86, 66)
    st.noot("fag", F["hendel"] + 1, 0.4, 45, 70)
    st.noot("fag", F["hendel"] + 2, 0.4, 44, 70)
    st.noot("fag", F["hendel"] + 3, 2.5, 38, 72)
    for j in range(8):
        st.noot("luit", F["hendel"] + 5 + j * 0.75, 0.6, (50, 57, 54, 57)[j % 4], 44)
    # and backwards home, piep, piep: the Ridderlied as a limping march
    mars(F["terug"], F["eind"] - 2, 46)
    lied("fag", F["terug"], 50, 82, rek=0.75, tot=F["eind"] - 2)
    lied("pic", F["terug"], 74, 60, rek=0.75, tot=F["eind"] - 2)
    for k in (38, 50, 57, 62, 66):
        st.noot("koper", F["eind"] - 1.6, 1.6, k, 74)
    return st


def stinger_ridderslag():
    """A knighting: two taps on the shoulder (dulcimer), three trumpets, the first bars of the Ridderlied, a warm D (~6 s)."""
    st = RidderStuk("ridderslag", "D", "majeur", 104, 4, seed=8402)
    st.zet_akkoorden(0, "1 5 1 1")
    st.spoor("staal", "hakkebord", 0.7, 0.5)
    for t in (0, 0.9):
        for k in (74, 81):
            st.noot("staal", t, 0.6, k, 70)
    st.spoor("trp", "trompet", 0.85, 0.5)
    st.spoor("hrn", "hoorn", 0.7, 0.5)
    for bar, beat, dur, g in st.LEIDMOTIEF[:8]:
        o, d = divmod(g, 7)
        st.noot("trp", 2 + (bar * 4 + beat) * 0.6, dur * 0.55, 62 + st.schaal[d] + 12 * o, 88)
        st.noot("hrn", 2 + (bar * 4 + beat) * 0.6, dur * 0.55, 50 + st.schaal[d] + 12 * o, 66)
    eind = 6.6
    st.spoor("str", "strijkers", 0.6, 0.5)
    st.spoor("pauk", "pauk", 0.6, 0.4)
    for i in range(6):
        st.noot("pauk", eind - 0.75 + i * 0.125, 0.12, 45, 38 + i * 6)
    st.noot("pauk", eind, 2, 38, 88)
    for k in (50, 57, 62, 66, 69, 74):
        st.noot("str", eind, 4, k, 58)
    st.noot("trp", eind, 3, 74, 84)
    st.spoor("glo", "glocken", 0.45, 0.6)
    for i, k in enumerate((86, 90, 93, 98)):
        st.noot("glo", eind + i * 0.15, 1.6, k, 52)
    return st


STINGERS = [stinger_ridderslag]

GEBIED_NAMEN = [s["naam"] for s in GEBIEDEN]
STAD_NAMEN = [s["naam"] for s in STEDEN]
BAAS_NAMEN = [s["naam"] for s in BAZEN]
STINGER_NAMEN = [f.__name__.replace("stinger_", "") for f in STINGERS]


def alle():
    """[(group, name, make(), render options)] for maak_muziek (via stukken.alle())."""
    l = []
    for s in GEBIEDEN:
        l.append(("gebied", s["naam"], (lambda s=s: _gebied(s)), {"galm": 3.2 if s.get("rustig") else 2.6, "rms": -25.0, "uitval": 2.0, "kwaliteit": 0.5}))
    for s in STEDEN:
        l.append(("stad", s["naam"], (lambda s=s: _gebied(s)), {"galm": 2.6, "rms": -25.0, "uitval": 2.0, "kwaliteit": 0.5}))
    lus = {"lus": True, "galm": 1.8, "rms": -21.0, "helder": 6500, "kwaliteit": 0.55}
    for s in BAZEN:
        l.append(("baas", s["naam"], (lambda s=s: _baas(s)), dict(lus)))
        zacht = s["naam"] in ("streng", "brie")
        l.append(("baas", s["naam"] + "_fase", (lambda s=s: _baas(s, fase=True)),
                  dict(lus, rms=-24.0 if zacht else -20.0, helder=7000, galm=2.6 if zacht else 1.8)))
        l.append(("fanfare", s["naam"], (lambda s=s: _fanfare(s)), {"galm": 2.2, "rms": -21.0, "uitval": 0.6, "kwaliteit": 0.5}))
    l.append(("baas", "brie_vals", _brie_vals, dict(lus)))
    l.append(("baas", "ridder_galop", (lambda: baas(dict(GALOP))), dict(lus)))
    l.append(("film", "ridder_finale", film_finale, {"galm": 2.2, "rms": -22.0, "uitval": 1.0, "kwaliteit": 0.55}))
    for f in STINGERS:
        l.append(("stinger", f.__name__.replace("stinger_", ""), f, {"galm": 2.6, "rms": -21.0, "uitval": 0.5, "kwaliteit": 0.5}))
    return l
