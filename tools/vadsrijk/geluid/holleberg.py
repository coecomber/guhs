"""
z10-leven: the music of zone 10, De Holle Berg (SPELEN10 9, BESLOTEN S7): a mountain that is hollow inside, seven halls from warm (west)
to grey (east). Town music only in Onderdak and the miners' choir in Dieptal; the halls have ambience (holleberg_sfeer.py) and three soft
area themes; bosses, the dungeon and the raid have their own music. World rule: further east = slower and lower; no guh theme here.

The LEITMOTIF of the zone is HET WERKLIED of the miners (WerkStuk, 4 bars of 4/4): "Een, twee, HAK! (pickaxe) | Een, twee, SOEP!" twice,
three notes and a hit per bar. The lullaby "Slaap maar, berg" is THE SAME TUNE in 3/4, in minor, slow (SLAAP, 8 bars): the hit is gone,
the miners are asleep. Het Vergeten Rijk hums fragments of it (the whole tune only after hq05), the warm cathedral sings it, Het Diepste
Gat slows the work song down until it is the lullaby, and the music disc is the lullaby as a song.

Pieces (group/name -> sounds/vadsrijk/muziek/<group>/<name>.ogg):
  stad/    zone10_onderdak_1/2 (accordion, wooden flute, knitting needles), zone10_dorp_dieptal_1/2 (the choir at the shift change)
  gebied/  holleberg_vergeten (+ _wijs), holleberg_kathedraal (+ _warm), holleberg_pers, holleberg_diepe_mijn (the dungeon)
  baas/    boorworm, kristalreus, bergeshart (field + victim); knipperlicht, stutreus, diepste_gat (De Diepe Mijn); knarsbeen, kwark,
           drukduim (De Grote Pers), each + _fase; drukduim_zacht (Drukduim's phase 3: slow, then soft)
  fanfare/ the same 9
  schijf/  slaap_maar_berg (the music disc, a song, not a loop)

Render only these (the SoundFont: GUHS_SF2, see maak_muziek.py), from the project root:  python tools/vadsrijk/geluid/holleberg.py [part of a name]
"""
import random

from componist import Stuk
from vormen import baas, fanfare, gebied


def _g(**k):
    d = {"gain": 0.8, "galm": 0.45}
    d.update(k)
    return d


# Het Werklied: (bar, beat, dur, scale degree). Beat 3 of every bar is empty: there the pickaxe hits.
WERK = [
    (0, 0, 1, 0), (0, 1, 1, 2), (0, 2, .7, 4),        # Een, twee, HAK!
    (1, 0, 1, 3), (1, 1, 1, 1), (1, 2, .7, -1),       # Een, twee, SOEP!
    (2, 0, 1, 2), (2, 1, 1, 4), (2, 2, .7, 5),        # Een, twee, HAK!
    (3, 0, 1, 4), (3, 1, 1, 1), (3, 2, 1.6, 0),       # Een, twee, SOEP!
]
# Slaap maar, berg: the same notes in 3/4 (no hit: one note per beat), then an answer that goes to sleep
SLAAP = [
    (0, 0, 1, 0), (0, 1, 1, 2), (0, 2, 1, 4),
    (1, 0, 1, 3), (1, 1, 1, 1), (1, 2, 1, -1),
    (2, 0, 1, 2), (2, 1, 1, 4), (2, 2, 1, 5),
    (3, 0, 1, 4), (3, 1, 1, 1), (3, 2, 1, 0),
    (4, 0, 1, 5), (4, 1, 1, 4), (4, 2, 1, 2),
    (5, 0, 1, 3), (5, 1, 1, 1), (5, 2, 1, -1),
    (6, 0, 1.5, 0), (6, 1.5, .5, 2), (6, 2, 1, 1),
    (7, 0, 3, 0),
]
# the chords under SLAAP (minor, one per bar; "x,y" = half a bar each)
SLAAP_AKK = "1 7 6 5m,1 6 7 1 1"


class WerkStuk(Stuk):
    """A Stuk (major, 4/4) whose leitmotif is Het Werklied."""
    LEIDMOTIEF = WERK
    LEIDMOTIEF_AKKOORDEN = "1 57 6m,4 5,1"


class WerkMineur(WerkStuk):
    """Het Werklied in a minor key (the dungeon, Het Diepste Gat)."""
    LEIDMOTIEF_AKKOORDEN = "1 7 6 5m,1"


def _key(st, g, rond):
    o, d = divmod(g, 7)
    return rond + st.schaal[d] - st.schaal[0] + 12 * o


def slaap(st, spoor, start, rond, vel, van=0, tot=8, rek=1.0, legato=0.95):
    """The lullaby (bars van..tot-1 of SLAAP) on a track of a 3/4 piece from 'start', around key 'rond' (its tonic)."""
    for bar, beat, dur, g in SLAAP:
        if van <= bar < tot:
            t = start + ((bar - van) * 3 + beat) * rek
            st.noot(spoor, t, dur * rek * legato, _key(st, g, rond), vel + (5 if beat == 0 else 0))


def werk(st, spoor, start, rond, vel, rek=1.0, legato=0.95):
    """Het Werklied (4 bars of 4/4, or rek=2: 8 bars, every note twice as long) from 'start'."""
    for bar, beat, dur, g in WERK:
        st.noot(spoor, start + (bar * 4 + beat) * rek, dur * rek * legato, _key(st, g, rond), vel + (8 if beat == 2 else 0))


def weg(st, spoor, a, e):
    """Takes the notes of a track that start in [a, e) out (a section's melody makes room for a tune)."""
    if spoor in st.sporen:
        st.sporen[spoor][3][:] = [n for n in st.sporen[spoor][3] if not a <= n[0] < e]


def drone(st, spoor, instr, keys, vel, gain=0.5, galm=0.6, stap=None):
    """A held hum over the whole piece (Het Bergeshart's A), re-struck every 'stap' beats (default 2 bars)."""
    st.spoor(spoor, instr, gain, galm)
    eind = max(e for _a, e, _p, _r in st.akkoorden)
    stap = stap or st.maat * 2
    t = 0.0
    while t < eind - 1e-6:
        d = min(stap, eind - t)
        for k in keys:
            st.noot(spoor, t, d * 0.98, k, vel)
        t += stap
    return st


# ------------------------------------------------------------------------------------------------ percussion (GM kit keys)
TIK, TAK, TRIANGEL, MUTE_TR, HAT, OPENHAT, KICK, SNARE, STOK, KLAP = 76, 77, 81, 80, 42, 46, 36, 38, 37, 39
TOM_L, TOM_M, BEKKEN, RIDEBEL, KOEBEL, AGOGO_H, AGOGO_L, GUIRO_K, GUIRO_L, CLAVES = 41, 45, 49, 53, 56, 67, 68, 73, 74, 75


def _zacht(patroon, f):
    return [(b, k, int(v * f)) for b, k, v in patroon]


BREI = [(0, TIK, 50), (0.5, TAK, 36), (1, TIK, 42), (1.5, TAK, 34), (2, TIK, 48), (2.5, TAK, 36), (2.75, TIK, 28), (3, TAK, 42), (3.5, TIK, 32)]   # recht, averecht
BREI3 = [(0, TIK, 44), (0.5, TAK, 32), (1, TIK, 36), (1.5, TAK, 28), (2, TIK, 38), (2.5, TAK, 30)]
HAK = [(0, TOM_L, 44), (1, STOK, 20), (2, STOK, 22), (3, KOEBEL, 64), (3, AGOGO_L, 52), (3.5, TOM_L, 26)]    # the pickaxe on beat 4
SOEP = [(0, TOM_L, 34), (1.5, MUTE_TR, 22), (3, KOEBEL, 50), (3, TRIANGEL, 36)]                                # the spoon on the pot
BOEM = [(0, KICK, 86), (0, TOM_L, 58), (2.5, OPENHAT, 16), (3, RIDEBEL, 14)]                                    # BOEM ... (steam) ... clank
SLAG = [(0, KICK, 78), (0.5, HAT, 36), (1, SNARE, 60), (1.5, HAT, 36), (2, KICK, 72), (2.5, KICK, 46), (3, SNARE, 62), (3.5, OPENHAT, 40)]
STAMP = [(0, KICK, 86), (0, TOM_L, 70), (1, KLAP, 44), (2, KICK, 82), (2, TOM_L, 66), (3, KLAP, 48), (3.5, KLAP, 36)]
KRAAK = [(0, GUIRO_L, 46), (0, KICK, 70), (1, GUIRO_K, 40), (2, GUIRO_L, 44), (2, KICK, 64), (3, GUIRO_K, 42), (3.5, TAK, 30)]   # props that creak on the beat
TAIKO = [(0, 45, 76), (1, 45, 50), (2, 45, 70), (2.5, 45, 48), (3, 50, 60)]


def _fase(drie=False, extra=None):
    """The zone-10 last phase: full drums, timpani, a string tremolo figure and a men's choir."""
    l = [("slag", "slagwerk", SLAG + [(0.75, HAT, 32), (2.75, HAT, 32), (3.75, SNARE, 44)] if not drie
          else [(0, KICK, 78), (0.5, HAT, 38), (1, SNARE, 62), (1.5, HAT, 38), (2, SNARE, 58), (2.5, OPENHAT, 42)], _g(gain=0.6, galm=0.2)),
         ("slag", "pauk", [(0, 41, 62), (2, 36, 56)] if drie else [(0, 41, 64), (2, 36, 58), (3.5, 36, 50)], _g(gain=0.6, galm=0.3)),
         ("ostinato", "tremolo", 64, 48, _g(gain=0.45, galm=0.4, figuur=(0, 7, 12) if drie else (0, 7, 12, 7), stap=0.25)),
         ("pad", "koor", 57, 52, _g(gain=0.5, galm=0.5, n=4))]
    return l + (extra or [])


# ------------------------------------------------------------------------------------------------------------- town tunes
STEDEN = [
    # Onderdak, the resistance town: a calm march for people who knit while they wait. In B the wooden flute plays Het Werklied.
    dict(naam="zone10_onderdak_1", toon="F", modus="majeur", bpm=92, maat=4, seed=10201, leidmotief="B", klasse=WerkStuk,
         A="1 4 1 5 | 1 4 5 1", B="",
         melodie=("accordeon", 62, 79, 66), melodie2=("blokfluit", 72, 88, 62), melodieB=("ocarina", 67, 84, 66),
         begeleiding=[("bas", "contrabas", 41, "kwart", 46, _g(gain=0.6)), ("pad", "warmpad", 57, 26, _g(gain=0.35)),
                      ("slag", "slagwerk", BREI, _g(gain=0.32, galm=0.25))],
         vol=[("tegen", "fagot", 50, 40, _g(gain=0.45)), ("arp", "gitaar", 55, 0.5, "golf", 30, _g(gain=0.45))],
         intro=[("slag", "slagwerk", BREI, _g(gain=0.32, galm=0.25)), ("bas", "contrabas", 41, "kwart", 40, _g(gain=0.6))],
         echo=("blokfluit", 0.75, 0.22, 12)),
    # The evening by the campfire: a slow waltz, the needles still going.
    dict(naam="zone10_onderdak_2", toon="Bb", modus="majeur", bpm=84, maat=3, seed=10202,
         A="1 6m 4 5 | 1 4 5 1", B="4 1 2m 5 | 6m 4 5 5",
         melodie=("ocarina", 67, 84, 62), melodie2=("accordeon", 62, 79, 60), melodieB=("klarinet", 62, 79, 60),
         begeleiding=[("wals", "accordeon", 58, 32, _g(gain=0.45)), ("bas", "contrabas", 38, "wals", 42, _g(gain=0.55)),
                      ("slag", "slagwerk", BREI3, _g(gain=0.28, galm=0.25))],
         vol=[("pad", "warmpad", 58, 26, _g(gain=0.35))],
         intro=[("wals", "accordeon", 58, 28, _g(gain=0.45))], echo=("ocarina", 1.0, 0.25, 0)),
    # Dieptal: the miners' choir at the shift change. Een, twee, HAK!  (the cowbell and the agogo are the pickaxes)
    dict(naam="zone10_dorp_dieptal_1", toon="D", modus="majeur", bpm=104, maat=4, seed=10211, leidmotief="A", klasse=WerkStuk,
         A="", B="6m 4 1 5 | 6m 4 57 5",
         melodie=("koor", 50, 64, 84, 0.9, 0.45), melodie2=("oohs", 50, 64, 80, 0.9, 0.45), melodieB=("koor", 50, 64, 76, 0.9, 0.45),
         begeleiding=[("bas", "tuba", 38, "kwint", 54, _g(gain=0.65)), ("slag", "slagwerk", HAK, _g(gain=0.5, galm=0.3)),
                      ("tegen", "trombone", 50, 42, _g(gain=0.4))],
         vol=[("pad", "oohs", 55, 30, _g(gain=0.35)), ("slag", "pauk", [(0, 38, 44), (3, 38, 36)], _g(gain=0.4))],
         intro=[("slag", "slagwerk", HAK, _g(gain=0.5, galm=0.3))]),
    # ... and the soup verse: lighter, a bit faster, a tuba that has already smelled the soup.
    dict(naam="zone10_dorp_dieptal_2", toon="G", modus="majeur", bpm=118, maat=4, seed=10212, leidmotief="A", klasse=WerkStuk,
         A="", B="4 1 2m 5 | 4 1 57 1",
         melodie=("oohs", 52, 67, 78, 0.9, 0.45), melodie2=("koor", 52, 67, 82, 0.9, 0.45), melodieB=("klarinet", 62, 79, 66),
         begeleiding=[("bas", "tuba", 36, "kwart", 56, _g(gain=0.7)), ("slag", "slagwerk", SOEP, _g(gain=0.45, galm=0.3)),
                      ("wals", "gitaar", 55, 34, _g(gain=0.4))],
         vol=[("arp", "marimba", 67, 0.5, "golf", 30, _g(gain=0.35))],
         intro=[("bas", "tuba", 36, "kwart", 50, _g(gain=0.7))]),
]

# ------------------------------------------------------------------------------------------------------------- area themes
GEBIEDEN = [
    # Het Vergeten Rijk: very soft, very low, a choir without words. Cold. Of the lullaby only fragments (fragmenten()).
    dict(naam="holleberg_vergeten", toon="C", modus="mineur", bpm=54, maat=3, seed=10301, rustig=True, kort=True,
         A="1 6 7 1 | 1 4 5m 1", B=SLAAP_AKK,
         melodie=("oohs", 48, 62, 44, 0.85, 0.6), melodie2=("koor", 48, 62, 40, 0.75, 0.6), melodieB=("oohs", 48, 62, 42, 0.85, 0.6),
         begeleiding=[("pad", "strijkers", 50, 24, _g(gain=0.4, galm=0.6)), ("bas", "contrabas", 36, "heel", 34, _g(gain=0.45))],
         vol=[("arp", "celesta", 79, 1.0, "op", 16, _g(gain=0.18, galm=0.75))],
         intro=[("pad", "strijkers", 50, 20, _g(gain=0.4, galm=0.6))]),
    # The cathedral: the heart hums an A (drone()), a few glass notes fall from the crystals.
    dict(naam="holleberg_kathedraal", toon="A", modus="mineur", bpm=58, maat=3, seed=10311, rustig=True, kort=True,
         A="1 4 6 1 | 1 6 4 1", B=SLAAP_AKK,
         melodie=("celesta", 72, 91, 44), melodie2=("glocken", 76, 93, 36), melodieB=("kristal", 72, 88, 40, 0.7, 0.6),
         begeleiding=[("pad", "glaspad", 57, 22, _g(gain=0.35, galm=0.65)), ("bas", "contrabas", 33, "heel", 30, _g(gain=0.4))],
         vol=[("arp", "kristal", 81, 1.0, "neer", 18, _g(gain=0.2, galm=0.75))],
         intro=[("pad", "glaspad", 57, 20, _g(gain=0.35, galm=0.65))], echo=("celesta", 1.5, 0.25, 12)),
    # De Grote Pers from outside: BOEM ... BOEM. Grey, a bassoon that hardly dares, steam between the blows.
    dict(naam="holleberg_pers", toon="C", modus="harm", bpm=66, maat=4, seed=10321, rustig=True, kort=True,
         A="1 1 6 5M | 1 4 5M 1", B="6 6 4 4 | 6 4 5M 5M",
         melodie=("fagot", 43, 60, 50), melodie2=("tuba", 38, 55, 46), melodieB=("trombone", 45, 62, 44),
         begeleiding=[("slag", "slagwerk", BOEM, _g(gain=0.55, galm=0.35)), ("slag", "pauk", [(0, 36, 62)], _g(gain=0.5, galm=0.4)),
                      ("bas", "contrabas", 36, "heel", 38, _g(gain=0.45)), ("pad", "glaspad", 52, 22, _g(gain=0.3))],
         vol=[("ostinato", "pizz", 48, 26, _g(gain=0.3, figuur=(0, 0, 7, 0), stap=1.0))],
         intro=[("slag", "slagwerk", BOEM, _g(gain=0.55, galm=0.35)), ("slag", "pauk", [(0, 36, 58)], _g(gain=0.5, galm=0.4))]),
    # De Diepe Mijn: dark and dripping, Het Werklied in pieces on a low clarinet; somewhere far away a pickaxe.
    dict(naam="holleberg_diepe_mijn", toon="D", modus="mineur", bpm=72, maat=4, seed=10331, rustig=True, kort=True, leidmotief="B", klasse=WerkMineur,
         A="1 6 7 1 | 1 4 5m 5m", B="",
         melodie=("klarinet", 50, 67, 56), melodie2=("fagot", 43, 60, 54), melodieB=("fagot", 43, 60, 56),
         begeleiding=[("arp", "druppels", 72, 1.0, "op", 22, _g(gain=0.25, galm=0.7)), ("bas", "pizz", 38, "kwint", 42, _g(gain=0.6)),
                      ("pad", "tremolo", 55, 22, _g(gain=0.3, galm=0.5)), ("slag", "slagwerk", [(0, TOM_L, 26), (3, KOEBEL, 12)], _g(gain=0.3, galm=0.5))],
         vol=[("pad", "strijkers", 50, 26, _g(gain=0.35))],
         intro=[("arp", "druppels", 72, 1.0, "op", 20, _g(gain=0.25, galm=0.7))], echo=("klarinet", 1.5, 0.22, 0)),
]


def _secties(st, kort=True):
    """Start beats of the sections of vormen.gebied: intro 2 bars, A, A2, B (8 each)."""
    B = st.maat
    return {"A": 2 * B, "A2": 10 * B, "B": 18 * B, "A3": 26 * B}


def _gebied(s, extra=None):
    s = dict(s)
    s.setdefault("klasse", Stuk)
    st = gebied(s)
    if extra:
        extra(st)
    return st


def fragmenten(st):
    """Het Vergeten Rijk: in B the choir starts the lullaby twice and forgets how it goes (bars 1-2 and 5-6 of SLAAP)."""
    b = _secties(st)["B"]
    rond = st.grond + 48
    for van in (0, 4):
        weg(st, "melodie_oohs", b + van * 3, b + (van + 2) * 3)
        slaap(st, "melodie_oohs", b + van * 3, rond, 46, van=van, tot=van + 2)
    return st


def wijs(st):
    """... after hq05 it remembers: the whole lullaby once through in B."""
    b = _secties(st)["B"]
    weg(st, "melodie_oohs", b, b + 24)
    slaap(st, "melodie_oohs", b, st.grond + 48, 48)
    return st


def hart(st, warm=False):
    """The heart's hum on A under the whole cathedral piece; warm: a chord layer of strings and the lullaby on a flute in B."""
    drone(st, "zoem", "halopad" if not warm else "warmpad", [45, 57], 34 if not warm else 40, gain=0.45)
    drone(st, "zoem_laag", "contrabas", [33], 26, gain=0.35, stap=st.maat * 4)
    if warm:
        st.spoor("warm_str", "strijkers", 0.45, 0.55)
        st.pad("warm_str", 0, max(e for _a, e, _p, _r in st.akkoorden), 60, 34, n=4)
        b = _secties(st)["B"]
        weg(st, "melodie_kristal", b, b + 24)
        st.spoor("slaap_fluit", "fluit", 0.6, 0.55)
        slaap(st, "slaap_fluit", b, st.grond + 60, 50)
    return st


def _vergeten_wijs():
    s = dict(next(g for g in GEBIEDEN if g["naam"] == "holleberg_vergeten"), naam="holleberg_vergeten_wijs")
    return _gebied(s, wijs)


def _kathedraal_warm():
    s = dict(next(g for g in GEBIEDEN if g["naam"] == "holleberg_kathedraal"), naam="holleberg_kathedraal_warm")
    s["begeleiding"] = [("pad", "warmpad", 57, 24, _g(gain=0.35, galm=0.6)), ("bas", "contrabas", 33, "heel", 32, _g(gain=0.45))]
    return _gebied(s, lambda st: hart(st, True))


# ------------------------------------------------------------------------------------------------------------- bosses
BAZEN = [
    # De Grote Boorworm (a Mika machine that bores through the mountain): tubas that rumble, a drill that never stops (snelstrijk trill)
    dict(naam="boorworm", toon="C", modus="harm", bpm=132, maat=4, seed=10401,
         A="1 1 6 5M | 1 4 5M 1", B="4 4 1 1 | 6 2d 5M 5M",
         melodie=("tuba", 38, 55, 92), melodie2=("trombone", 48, 65, 88),
         begeleiding=[("ostinato", "snelstrijk", 48, 50, _g(gain=0.55, figuur=(0, 1, 0, 1), stap=0.125)), ("bas", "contrabas", 36, "kwart", 60, _g(gain=0.8)),
                      ("slag", "slagwerk", STAMP, _g(gain=0.65, galm=0.25))],
         vol=[("pad", "koper", 52, 44, _g(gain=0.45)), ("slag", "taiko", TAIKO, _g(gain=0.5))],
         verdubbel=("fagot", 12, 0, 58, 0.5, 0.3), fase=_fase(extra=[("ostinato", "tremolo", 72, 44, _g(gain=0.35, figuur=(0, 1), stap=0.125))]),
         fanfare=dict(lead="trombone", koper="tuba", glans="glocken")),
    # De Kristalreus: glass, slow and heavy, a giant who would rather sleep (a yawn of the vibraphone at the end of each phrase)
    dict(naam="kristalreus", toon="E", modus="mineur", bpm=80, maat=3, seed=10402,
         A="1 6 4 5m | 1 6 7 1", B="6 7 1 1 | 4 6 5M 5M",
         melodie=("vibrafoon", 60, 77, 88), melodie2=("cello", 48, 65, 84),
         begeleiding=[("bas", "contrabas", 40, "wals", 58, _g(gain=0.8)), ("slag", "taiko", [(0, 45, 74), (2, 50, 44)], _g(gain=0.6)),
                      ("arp", "kristal", 76, 0.5, "golf", 40, _g(gain=0.35, galm=0.6))],
         vol=[("pad", "glaspad", 59, 44, _g(gain=0.45)), ("slag", "buisklok", [(0, 52, 34)], _g(gain=0.35, galm=0.6))],
         verdubbel=("glocken", 12, 0, 46, 0.4, 0.5), fase=_fase(drie=True, extra=[("arp", "celesta", 81, 0.5, "golf", 40, _g(gain=0.35, galm=0.6))]),
         fanfare=dict(lead="vibrafoon", glans="celesta", zacht=True, bpm=88)),
    # Het Bergeshart (it fights out of fear: nobody gets hit): a humming that grows warm; the last phase is hope, not drums
    dict(naam="bergeshart", toon="A", modus="dorisch", bpm=92, maat=4, seed=10403,
         A="1 7 4 1 | 1 4 7 5m", B="4 4 1 1 | 6 4 5M 5M",
         melodie=("hoorn", 55, 72, 84), melodie2=("cello", 50, 67, 80),
         begeleiding=[("pad", "oohs", 57, 46, _g(gain=0.5, galm=0.55)), ("bas", "contrabas", 33, "heel", 56, _g(gain=0.7)),
                      ("slag", "pauk", [(0, 45, 56), (2, 40, 40)], _g(gain=0.5, galm=0.4)), ("ostinato", "pizz", 57, 42, _g(gain=0.45, figuur=(0, 7, 12, 7), stap=0.5))],
         vol=[("arp", "harp", 64, 0.5, "golf", 40, _g(gain=0.45)), ("pad", "halopad", 57, 30, _g(gain=0.35))],
         verdubbel=("viool", 12, 0, 52, 0.45, 0.45),
         fase=[("pad", "strijkers", 60, 50, _g(gain=0.5, galm=0.5)), ("arp", "glocken", 81, 0.5, "golf", 34, _g(gain=0.3, galm=0.6)),
               ("pad", "koor", 57, 48, _g(gain=0.45, galm=0.55, n=4)), ("slag", "slagwerk", [(0, KICK, 52), (2, KICK, 44), (3, TRIANGEL, 26)], _g(gain=0.45))],
         fase_dubbel=("fluit", 12, 0, 56, 0.5, 0.45),
         fanfare=dict(lead="hoorn", glans="celesta", zacht=True, bpm=88)),
    # ---- the dungeon: De Diepe Mijn
    # Knipperlicht: a music box in the dark that hesitates (hapert()), like a lamp that flickers
    dict(naam="knipperlicht", toon="F#", modus="mineur", bpm=112, maat=3, seed=10411,
         A="1 6 4 5m | 1 6 7 1", B="4 1 7 3 | 4 6 5M 5M",
         melodie=("speeldoos", 72, 91, 90), melodie2=("celesta", 69, 88, 86),
         begeleiding=[("bas", "pizz", 42, "wals", 56, _g(gain=0.7)), ("wals", "celesta", 66, 40, _g(gain=0.4)),
                      ("slag", "slagwerk", [(0, KICK, 66), (1, TIK, 34), (2, TAK, 30)], _g(gain=0.5, galm=0.3))],
         vol=[("pad", "strijkers", 57, 42, _g(gain=0.45)), ("ostinato", "tremolo", 66, 36, _g(gain=0.35, figuur=(0, 7, 12), stap=0.5))],
         verdubbel=("glocken", 12, 0, 44, 0.4, 0.5), fase=_fase(drie=True),
         fanfare=dict(lead="speeldoos", glans="glocken", zacht=True, bpm=100)),
    # De Stutreus: a giant of props and beams; everything creaks on the beat (the guiros)
    dict(naam="stutreus", toon="G", modus="dorisch", bpm=100, maat=4, seed=10412,
         A="1 1 4 1 | 7 4 5m 1", B="4 4 7 7 | 4 7 5M 5M",
         melodie=("fagot", 46, 63, 90), melodie2=("cello", 48, 65, 86),
         begeleiding=[("slag", "slagwerk", KRAAK, _g(gain=0.6, galm=0.25)), ("bas", "contrabas", 43, "kwart", 60, _g(gain=0.8)),
                      ("ostinato", "pizz", 55, 48, _g(gain=0.5, figuur=(0, 0, 7, 0), stap=0.5))],
         vol=[("pad", "strijkers", 55, 42, _g(gain=0.45)), ("slag", "taiko", [(0, 45, 60), (2, 45, 50)], _g(gain=0.45))],
         verdubbel=("hobo", 12, 0, 50, 0.45, 0.35), fase=_fase(extra=[("slag", "slagwerk", [(1, GUIRO_L, 50), (3, GUIRO_L, 50)], _g(gain=0.4))]),
         fanfare=dict(lead="fagot", koper="tuba", glans="glocken")),
    # Het Diepste Gat: Het Werklied, twice as slow (werk_traag()); its last phase is the same tune on a music box: the lullaby
    dict(naam="diepste_gat", toon="D", modus="majeur", bpm=96, maat=4, seed=10413, klasse=WerkStuk,
         A="1 1 57 57 6m 4 5 1", B="6m 3m 4 1 | 6m 4 57 5",
         melodie=("koper", 50, 67, 90), melodie2=("klarinet", 62, 79, 84),
         begeleiding=[("slag", "slagwerk", _zacht(HAK, 1.2), _g(gain=0.55, galm=0.3)), ("bas", "tuba", 38, "kwart", 60, _g(gain=0.8)),
                      ("pad", "koor", 57, 44, _g(gain=0.45, galm=0.5))],
         vol=[("slag", "pauk", [(0, 38, 54), (3, 45, 44)], _g(gain=0.5)), ("tegen", "trombone", 50, 50, _g(gain=0.5))],
         fanfare=dict(lead="hoorn", glans="speeldoos", zacht=True, bpm=90)),
    # ---- the raid: De Grote Pers
    # Knokkel Knarsbeen (forty years of knees): a creaking work song, every THIRD beat a KNARS (knars())
    dict(naam="knarsbeen", toon="D", modus="dorisch", bpm=110, maat=4, seed=10431,
         A="1 7 4 1 | 1 4 7 1", B="4 4 1 1 | 7 2m 5m 5m",
         melodie=("trombone", 48, 65, 90), melodie2=("fagot", 46, 63, 86),
         begeleiding=[("bas", "tuba", 38, "kwart", 62, _g(gain=0.8)), ("slag", "slagwerk", [(0, KICK, 74), (1, STOK, 34), (2, KICK, 66), (3, STOK, 38)], _g(gain=0.55, galm=0.2)),
                      ("ostinato", "pizz", 50, 50, _g(gain=0.5, figuur=(0, 7, 0, 10), stap=0.5))],
         vol=[("pad", "koper", 55, 42, _g(gain=0.45)), ("slag", "pauk", [(0, 38, 50)], _g(gain=0.45))],
         verdubbel=("hoorn", 12, 0, 56, 0.5, 0.35), fase=_fase(),
         fanfare=dict(lead="trombone", koper="tuba", glans="glocken")),
    # Kwark, the clerk: a frantic office polka, the typewriter rattling and a bell at the end of every line (typemachine())
    dict(naam="kwark", toon="A", modus="mineur", bpm=160, maat=4, seed=10432,
         A="1 5m 1 5m | 4 1 5M 1", B="6 7 1 1 | 4 6 5M 5M",
         melodie=("klavecimbel", 64, 83, 88), melodie2=("piccolo", 74, 91, 80),
         begeleiding=[("bas", "tuba", 33, "kwint", 62, _g(gain=0.75)), ("wals", "accordeon", 57, 44, _g(gain=0.45)),
                      ("slag", "slagwerk", [(0, KICK, 70), (1, SNARE, 50), (2, KICK, 64), (3, SNARE, 52)], _g(gain=0.5, galm=0.2))],
         vol=[("ostinato", "pizz", 57, 46, _g(gain=0.45, figuur=(0, 7, 12, 7), stap=0.5)), ("pad", "strijkers", 60, 40, _g(gain=0.4))],
         verdubbel=("xylofoon", 12, 0, 50, 0.4, 0.3), fase=_fase(),
         fanfare=dict(lead="klavecimbel", glans="glocken", bpm=120)),
    # Maarschalk Drukduim: one word per beat (kwartier()), low brass, heavy; his last phase plays two melodies at once (twee())
    dict(naam="drukduim", toon="C", modus="harm", bpm=84, maat=4, seed=10433,
         A="1 6 4 5M | 1 6 2d 5M", B="1 6 4 5M | 1 6 2d 5M",
         melodie=("koper", 46, 63, 96), melodie2=("trombone", 50, 67, 92),
         begeleiding=[("slag", "taiko", [(0, 45, 80), (1, 45, 58), (2, 45, 74), (3, 45, 58)], _g(gain=0.6)), ("bas", "tuba", 36, "kwart", 66, _g(gain=0.85)),
                      ("slag", "slagwerk", [(0, KICK, 80), (2, KICK, 76), (3.5, SNARE, 40)], _g(gain=0.55, galm=0.2))],
         vol=[("pad", "koor", 55, 48, _g(gain=0.45)), ("slag", "pauk", [(0, 36, 60), (2, 43, 52)], _g(gain=0.5))],
         verdubbel=("tuba", -12, 0, 62, 0.5, 0.25), fase=_fase(), fase_dubbel=("trompet", 12, 0, 58, 0.5, 0.35),
         fanfare=dict(lead="hoorn", koper="tuba", glans="klokken")),
]
# Drukduim's phase 3: slow, then soft (no fase, no fanfare of its own)
ZACHT = dict(naam="drukduim_zacht", toon="C", modus="harm", bpm=58, maat=4, seed=10434,
             A="1 6 4 5M | 1 6 2d 5M", B="4 1 6 5M | 4 1 5M 1",
             melodie=("hoorn", 50, 67, 62), melodie2=("fluit", 67, 84, 56),
             begeleiding=[("pad", "strijkers", 57, 34, _g(gain=0.45, galm=0.55)), ("bas", "contrabas", 36, "heel", 40, _g(gain=0.5)),
                          ("arp", "harp", 60, 1.0, "op", 30, _g(gain=0.4, galm=0.6))],
             vol=[("pad", "koor", 55, 28, _g(gain=0.35, galm=0.6))])


# ------------------------------------------------------------------------------------------------------------- post-passes
def _melodisch(naam):
    return naam.startswith(("melodie_", "dubbel_", "fase_"))


def hapert(st, seed):
    """Knipperlicht: the music box hesitates: notes come a little late, a few twice, a few not at all. Decided per note (start + pitch
    class), so the normal loop and the fase loop hesitate at the very same spots."""
    for naam, sp in st.sporen.items():
        if not _melodisch(naam):
            continue
        uit = []
        for s, d, k, v in sp[3]:
            r = random.Random(hash((round(s, 3), k % 12, seed)))
            x = r.random()
            if x < 0.07:
                continue
            if x < 0.17:
                uit.append((s, min(d, 0.12), k, int(v * 0.8)))
                uit.append((s + 0.18, max(0.1, d - 0.18), k, v))
            elif x < 0.32:
                uit.append((s + r.choice((0.12, 0.2)), max(0.1, d - 0.2), k, v))
            else:
                uit.append((s, d, k, v))
        sp[3][:] = uit
    return st


def knars(st):
    """Knarsbeen: every third beat a KNARS (a long guiro, a low bell and a wooden knock): 3 against 4, the loop is 120 beats."""
    st.spoor("knars_slag", "slagwerk", 0.6, 0.35)
    st.spoor("knars_bel", "buisklok", 0.45, 0.5)
    eind = max(e for _a, e, _p, _r in st.akkoorden)
    t = 0.0
    while t < eind - 1e-6:
        st.noot("knars_slag", t, 0.6, GUIRO_L, 92)
        st.noot("knars_slag", t, 0.3, TOM_L, 70)
        st.noot("knars_bel", t, 1.0, 38, 60)
        t += 3
    return st


def typemachine(st):
    """Kwark: the typewriter (little wood clicks on the eighths) and its bell at the end of every line (every two bars)."""
    st.spoor("tik", "slagwerk", 0.45, 0.2)
    st.spoor("ting", "glocken", 0.5, 0.4)
    r = random.Random(10432)
    eind = max(e for _a, e, _p, _r in st.akkoorden)
    t = 0.0
    while t < eind - 1e-6:
        if (t % 8) < 7:
            st.noot("tik", t, 0.1, r.choice((TIK, TAK, CLAVES)), r.randint(30, 52))
        else:
            st.noot("tik", t, 0.3, TRIANGEL, 70)
            st.noot("ting", t, 1.0, 96, 76)
        t += 0.5
    return st


def kwartier(st):
    """Drukduim: one word per beat: every melody note starts on a beat and lasts until just before the next."""
    for naam, sp in st.sporen.items():
        if not _melodisch(naam):
            continue
        gezien, uit = set(), []
        for s, d, k, v in sorted(sp[3]):
            b = float(round(s))
            if b in gezien:
                continue
            gezien.add(b)
            uit.append((b, max(0.85, round(d) * 0.9), k, v))
        sp[3][:] = uit
    return st


def twee(st):
    """Drukduim's last phase: the B melody also sounds during A and A2, on trumpets: two melodies at once."""
    bron = st.sporen.get("melodie_trombone")
    if not bron:
        return st
    B = st.maat
    a, b, a2 = 2 * B, 10 * B, 18 * B
    st.spoor("twee_trompet", "trompet", 0.55, 0.35)
    for s, d, k, v in list(bron[3]):
        if b <= s < a2:
            st.noot("twee_trompet", s - b + a, d, k + 12, v - 14)
            st.noot("twee_trompet", s - b + a2, d, k + 12, v - 10)
    return st


def werk_traag(st):
    """Het Diepste Gat: A and A2 are Het Werklied twice as slow (8 bars, the chords of A follow it) on the low brass."""
    B = st.maat
    rond = st.dichtstbij(56, [st.grond])
    for a in (2 * B, 18 * B):
        weg(st, "melodie_koper", a, a + 8 * B)
        werk(st, "melodie_koper", a, rond, 88, rek=2.0)
    return st


def alleen(st, houd, instr, vel, extra=(), gain=1.0):
    """Only the melody tracks stay (on one instrument) plus a few soft ones: Het Diepste Gat asleep."""
    uit = {}
    for naam, (ins, g, w, noten) in st.sporen.items():
        if naam in houd:
            uit[naam] = [instr, gain, 0.6, [(s, d, k, max(30, min(80, int(v * vel)))) for s, d, k, v in noten]]
        elif naam in extra:
            uit[naam] = [ins, g * 0.5, 0.6, [(s, d, k, int(v * 0.5)) for s, d, k, v in noten]]
    st.sporen = uit
    return st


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
    n = s["naam"]
    if n == "diepste_gat":
        st = werk_traag(baas(s))
        if fase:   # the same tune on a music box, the choir hums under it: the lullaby
            st = _harp(alleen(st, ("melodie_koper", "melodie_klarinet"), "speeldoos", 0.7, extra=("pad_koor",), gain=0.95))
        return st
    st = baas(s, fase=fase)
    if n == "knipperlicht":
        hapert(st, 41)
    elif n == "knarsbeen":
        knars(st)
    elif n == "kwark":
        typemachine(st)
    elif n == "drukduim":
        kwartier(st)
        if fase:
            twee(st)
    return st


def _zacht_baas():
    return kwartier(baas(dict(ZACHT, klasse=Stuk)))


def _fanfare(s):
    s = dict(s)
    s.setdefault("klasse", Stuk)
    return fanfare(s)


# ------------------------------------------------------------------------------------------------------------- the music disc
def schijf_slaap_maar_berg():
    """The music disc "Slaap maar, berg": the lullaby as a little song (3/4, A minor, ~2 minutes). A music box alone, then the miners
    hum it, a middle part on strings (the answer of the mountain), everybody once more, and the music box says goodnight."""
    st = Stuk("slaap_maar_berg", "A", "mineur", 66, 3, seed=10501)
    B = 3
    rond = st.grond + 60
    t = 0.0
    secties = []
    for naam, rij in (("intro", "1 1"), ("v1", SLAAP_AKK), ("v2", SLAAP_AKK), ("brug", "6 7 1 1 | 4 6 5M 5M"), ("v3", SLAAP_AKK),
                      ("slot", "1 1 1 1")):
        st.zet_akkoorden(t, rij.replace("|", " ").replace("  ", " "))
        lengte = len(rij.replace("|", " ").split()) * B
        secties.append((naam, t, t + lengte))
        t += lengte
    st.spoor("doos", "speeldoos", 0.7, 0.55)
    st.spoor("hum", "oohs", 0.75, 0.6)
    st.spoor("hum2", "koor", 0.5, 0.6)
    st.spoor("str", "strijkers", 0.5, 0.55)
    st.spoor("harp", "harp", 0.55, 0.55)
    st.spoor("bas", "contrabas", 0.45, 0.45)
    st.spoor("cel", "cello", 0.55, 0.5)
    st.spoor("glo", "celesta", 0.35, 0.65)
    S = {n: (a, e) for n, a, e in secties}
    # intro: the harp turns the music box
    st.arpeggio("harp", *S["intro"], 57, 34, stap=0.5, vorm="golf")
    # verse 1: the music box alone, the harp under it
    slaap(st, "doos", S["v1"][0], rond + 12, 62)
    st.arpeggio("harp", *S["v1"], 57, 32, stap=1.0, vorm="op")
    # verse 2: the miners hum it, low; the music box answers an octave up, a bar later (only the first half)
    slaap(st, "hum", S["v2"][0], rond - 12, 64)
    for bar, beat, dur, g in SLAAP[:12]:
        st.noot("doos", S["v2"][0] + 3 + bar * 3 + beat, dur * 0.9, _key(st, g, rond + 12), 44)
    st.pad("str", *S["v2"], 57, 30)
    st.bas("bas", *S["v2"], 33, 38)
    # middle: the mountain answers on the cello, a cradle of strings
    st.periode("cel", S["brug"][0], 58, 50, 65, rustig=True)
    st.pad("str", *S["brug"], 59, 36)
    st.pad("hum2", *S["brug"], 55, 26)
    st.bas("bas", *S["brug"], 33, 40, stijl="wals")
    st.arpeggio("glo", *S["brug"], 79, 22, stap=1.5, vorm="neer")
    # verse 3: everybody, softly
    slaap(st, "hum", S["v3"][0], rond, 60)
    slaap(st, "doos", S["v3"][0], rond + 12, 56)
    st.pad("str", *S["v3"], 60, 34, n=4)
    st.pad("hum2", *S["v3"], 55, 28)
    st.bas("bas", *S["v3"], 33, 40)
    st.arpeggio("harp", *S["v3"], 57, 28, stap=1.0, vorm="op")
    # goodnight: the first bar once more on the music box, slower, then the tonic
    a = S["slot"][0]
    for i, (bar, beat, dur, g) in enumerate(SLAAP[:3]):
        st.noot("doos", a + i * 1.5, 1.4, _key(st, g, rond + 12), 50 - i * 4)
    st.noot("doos", a + 5, 4, rond + 12, 42)
    for k in (45, 52, 57, 60, 64):
        st.noot("str", a + 4.5, 7, k, 30)
    st.noot("glo", a + 6, 3, rond + 24, 30)
    return st


GEBIED_NAMEN = [s["naam"] for s in GEBIEDEN] + ["holleberg_vergeten_wijs", "holleberg_kathedraal_warm"]
STAD_NAMEN = [s["naam"] for s in STEDEN]
BAAS_NAMEN = [s["naam"] for s in BAZEN]


def alle():
    """[(group, name, make(), render options)] for maak_muziek (via stukken.alle())."""
    l = []
    extra = {"holleberg_vergeten": fragmenten, "holleberg_kathedraal": hart}
    for s in GEBIEDEN:
        l.append(("gebied", s["naam"], (lambda s=s: _gebied(s, extra.get(s["naam"]))),
                  {"galm": 3.2 if s.get("rustig") else 2.6, "rms": -25.0, "uitval": 2.0, "kwaliteit": 0.5}))
    rustig = {"galm": 3.2, "rms": -25.0, "uitval": 2.0, "kwaliteit": 0.5}
    l.append(("gebied", "holleberg_vergeten_wijs", _vergeten_wijs, dict(rustig)))
    l.append(("gebied", "holleberg_kathedraal_warm", _kathedraal_warm, dict(rustig)))
    for s in STEDEN:
        l.append(("stad", s["naam"], (lambda s=s: _gebied(s)), {"galm": 2.6, "rms": -25.0, "uitval": 2.0, "kwaliteit": 0.5}))
    lus = {"lus": True, "galm": 1.8, "rms": -21.0, "helder": 6500, "kwaliteit": 0.55}
    for s in BAZEN:
        l.append(("baas", s["naam"], (lambda s=s: _baas(s)), dict(lus)))
        zacht = s["naam"] in ("diepste_gat", "bergeshart")
        l.append(("baas", s["naam"] + "_fase", (lambda s=s: _baas(s, fase=True)),
                  dict(lus, rms=-23.0 if zacht else -20.0, helder=7000, galm=2.4 if zacht else 1.8)))
        l.append(("fanfare", s["naam"], (lambda s=s: _fanfare(s)), {"galm": 2.2, "rms": -21.0, "uitval": 0.6, "kwaliteit": 0.5}))
    l.append(("baas", "drukduim_zacht", _zacht_baas, dict(lus, rms=-23.0, galm=2.6)))
    l.append(("schijf", "slaap_maar_berg", schijf_slaap_maar_berg, {"galm": 2.8, "rms": -23.0, "uitval": 2.5, "kwaliteit": 0.5}))
    return l


def main(deel):
    """Only these pieces (maak_muziek's word filter would also catch pieces of other zones)."""
    import os

    import maak_muziek as M
    from componist import schrijf_midi
    werk_ = []
    woorden = [d for d in deel if not d.startswith("--")]
    for groep, naam, maak, opties in alle():
        if woorden and not any(d in naam or d == groep for d in woorden):
            continue
        mid = os.path.join(M.MIDI, groep, naam + ".mid")
        os.makedirs(os.path.dirname(mid), exist_ok=True)
        schrijf_midi(maak(), mid)
        werk_.append((groep, naam, mid, opties))
    if "--alleen-midi" in deel:
        return
    from concurrent.futures import ProcessPoolExecutor
    with ProcessPoolExecutor(max_workers=int(os.environ.get("GUHS_GELUID_PROC", "6"))) as ex:
        for regel in ex.map(M.render_een, werk_):
            print(regel, flush=True)


if __name__ == "__main__":
    import sys
    main(sys.argv[1:])
