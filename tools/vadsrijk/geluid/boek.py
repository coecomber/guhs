"""
Z9-leven: the music of zone 9, Het Opengeslagen Boek (VERHAAL9, BOUWPLAN9 10.11). A giant storybook lies open: music for reading aloud,
celesta and toy piano, pizzicato, a clarinet that tells, a music box in the fold. Every group of tales has its own sound:

  page     (boek_papier, by night boek_papier_nacht): the storyteller turns a page
  fold     (boek_vouw): the brook in the spine, paper birds
  ink      (boek_inkt): slow, round and dark, a bassoon that drips
  thorns   (boek_dut): round the thorn hedge and the castle in it: a lullaby that yawns in the middle of its own tune
  huisjes  (boek_huisjes): the little houses and the wood (toren, bigguhs, guhbin, oma, blubs)
  hof      (boek_hof): the ball, the wardrobe, the castle of boots: a minuet that has lost a shoe
  water    (boek_water): the frog's well and the ugly guh's bay
  wonder   (boek_wonder): Guhland and De Klos: five beats in a bar of four, almost
  town     z9_boekenlegger_1/2: the bookmark, where everybody reads

The LEITMOTIF of the zone is HET SLOTLIED: four bars whose last note is missing (the ends of the tales are gone, so it stops on the
second degree). The stinger "slotregel" gives that note back, "ezelsoor" plays the whole song with its end, and so does the last phase of the wolf.

Pieces (group/name -> sounds/vadsrijk/muziek/<group>/<name>.ogg): gebied/ the nine above + the night page; stad/ two; baas/ wolf, wolf_fase,
wolf_oma (phase 2, knitting); fanfare/ wolf; stinger/ slotregel, ezelsoor.

Render only these (the SoundFont: GUHS_SF2, see maak_muziek.py), from the project root:  python tools/vadsrijk/geluid/boek.py [part of a name]
"""
from componist import Stuk
from vormen import baas, fanfare, gebied


def _g(**k):
    d = {"gain": 0.8, "galm": 0.45}
    d.update(k)
    return d


class BoekStuk(Stuk):
    """A Stuk whose leitmotif is Het Slotlied WITHOUT its end: it climbs a little stair, looks over the edge and stops one step too early."""
    LEIDMOTIEF = [
        (0, 0, 1, 4), (0, 1, .5, 2), (0, 1.5, .5, 4), (0, 2, 1.5, 7), (0, 3.5, .5, 6),
        (1, 0, 1, 5), (1, 1, .5, 3), (1, 1.5, .5, 5), (1, 2, 2, 4),
        (2, 0, 1, 3), (2, 1, .5, 1), (2, 1.5, .5, 3), (2, 2, 1, 2), (2, 3, 1, 0),
        (3, 0, 1, 3), (3, 1, 1, 2), (3, 2, 2, 1),
    ]
    LEIDMOTIEF_AKKOORDEN = "1 4 2m,6m 5"


class SlotStuk(BoekStuk):
    """The same with its end."""
    LEIDMOTIEF = BoekStuk.LEIDMOTIEF[:-3] + [(3, 0, .75, 3), (3, .75, .25, 2), (3, 1, 1, 1), (3, 2, 2, 0)]
    LEIDMOTIEF_AKKOORDEN = "1 4 2m,6m 5,1"


# ------------------------------------------------------------------------------------------------ percussion (GM kit keys)
TIK, TAK, TRIANGEL, HAT, OPENHAT, KICK, SNARE, KLAP, TAMB, SCHUD = 76, 77, 81, 42, 46, 36, 38, 39, 54, 82
TOM_L, TOM_M, BEKKEN, RASP = 41, 45, 49, 73


def _zacht(patroon, f):
    return [(b, k, int(v * f)) for b, k, v in patroon]


BLAD = [(0, SCHUD, 26), (1.5, SCHUD, 16), (2, TRIANGEL, 16), (3, SCHUD, 22), (3.5, SCHUD, 14)]           # a page that rustles in time
BLAD3 = [(0, SCHUD, 24), (1, SCHUD, 14), (2, SCHUD, 18)]
TIKTAK = [(0, TIK, 34), (1, TAK, 26), (2, TIK, 32), (3, TAK, 26)]
TROM = [(0, TOM_L, 44), (1, TAMB, 26), (1.5, TOM_M, 28), (2, TOM_L, 40), (3, TAMB, 28)]
SLAG = [(0, KICK, 78), (0.5, HAT, 36), (1, SNARE, 58), (1.5, HAT, 36), (2, KICK, 72), (2.5, KICK, 46), (3, SNARE, 60), (3.5, OPENHAT, 38)]
SLUIP = [(0, KICK, 64), (1, RASP, 26), (1.5, TAK, 34), (2, KICK, 58), (3, RASP, 28), (3.5, TIK, 38)]
BREI = [(0, TIK, 52), (0.5, TAK, 38), (1, TIK, 44), (1.5, TAK, 36), (2, TIK, 50), (2.5, TAK, 38), (2.75, TIK, 30), (3, TAK, 44), (3.5, TIK, 34)]    # recht, averecht

# ------------------------------------------------------------------------------------------------------------- area themes
GEBIEDEN = [
    # The pages: somebody reads aloud. Celesta and clarinet over pizzicato, the Slotlied (without its end) in B.
    dict(naam="boek_papier", toon="F", modus="majeur", bpm=92, maat=4, seed=9101, leidmotief="B", klasse=BoekStuk,
         A="1 3m 4 1 | 2m 5 6m 5", B="",
         melodie=("klarinet", 64, 82, 68), melodie2=("celesta", 72, 91, 64), melodieB=("fluit", 72, 89, 68),
         begeleiding=[("bas", "pizz", 41, "kwint", 48, _g(gain=0.65)), ("arp", "harp", 57, 0.5, "golf", 40, _g(gain=0.65)),
                      ("slag", "slagwerk", BLAD, _g(gain=0.3, galm=0.3))],
         vol=[("pad", "strijkers", 60, 32, _g(gain=0.4)), ("arp", "glocken", 84, 1.0, "op", 24, _g(gain=0.22))],
         intro=[("arp", "harp", 57, 0.5, "golf", 36, _g(gain=0.65))], echo=("celesta", 0.5, 0.28, 12)),
    # By night: the same page, one lamp.
    dict(naam="boek_papier_nacht", toon="D", modus="majeur", bpm=62, maat=4, seed=9102, rustig=True, kort=True, leidmotief="A", klasse=BoekStuk,
         A="", B="4 1 2m 5 | 4 3m 2m 5",
         melodie=("speeldoos", 74, 93, 56), melodie2=("ocarina", 67, 84, 54), melodieB=("vibrafoon", 67, 86, 56),
         begeleiding=[("arp", "harp", 50, 1.0, "op", 38, _g(gain=0.65)), ("pad", "warmpad", 57, 28, _g(gain=0.35)),
                      ("bas", "contrabas", 38, "heel", 38, _g(gain=0.45))],
         intro=[("arp", "harp", 50, 1.0, "op", 34, _g(gain=0.65))], echo=("speeldoos", 1.0, 0.3, 0)),
    # The fold: the Zijdebeek in the spine, paper birds that dive and change their mind.
    dict(naam="boek_vouw", toon="G", modus="lydisch", bpm=84, maat=3, seed=9103,
         A="1 2 1 5 | 6m 2 4 5", B="3m 6m 2 5 | 1 2 5 5",
         melodie=("fluit", 72, 91, 66), melodie2=("panfluit", 67, 86, 64), melodieB=("piccolo", 77, 93, 54),
         begeleiding=[("arp", "harp", 55, 0.5, "golf", 44, _g(gain=0.75)), ("bas", "contrabas", 43, "heel", 42, _g(gain=0.5)),
                      ("slag", "slagwerk", BLAD3, _g(gain=0.22, galm=0.4))],
         vol=[("arp", "kalimba", 79, 0.5, "golf", 26, _g(gain=0.25)), ("pad", "strijkers", 59, 28, _g(gain=0.35))],
         intro=[("arp", "harp", 55, 0.5, "golf", 40, _g(gain=0.75))], echo=("panfluit", 0.75, 0.3, 0)),
    # The ink: it runs very slowly and has all the time.
    dict(naam="boek_inkt", toon="C", modus="dorisch", bpm=66, maat=4, seed=9104, rustig=True,
         A="1 4 1 7 | 1 3 4 1", B="7 3 4 1 | 7 4 5m 5m",
         melodie=("fagot", 46, 63, 72), melodie2=("klarinet", 58, 75, 62), melodieB=("cello", 48, 65, 64),
         begeleiding=[("bas", "pizz", 36, "kwint", 46, _g(gain=0.7)), ("pad", "warmpad", 55, 32, _g(gain=0.45)),
                      ("arp", "vibrafoon", 67, 1.0, "neer", 28, _g(gain=0.35, galm=0.6)), ("slag", "slagwerk", [(0, TOM_L, 24), (2.5, TIK, 18)], _g(gain=0.28))],
         vol=[("arp", "druppels", 72, 1.0, "op", 18, _g(gain=0.16, galm=0.7))],
         intro=[("bas", "pizz", 36, "kwint", 42, _g(gain=0.7))], echo=("klarinet", 1.5, 0.22, 12)),
    # The thorn hedge and the castle in it: a lullaby. It nods off in B.
    dict(naam="boek_dut", toon="Eb", modus="majeur", bpm=58, maat=3, seed=9105, rustig=True, kort=True,
         A="1 4 1 5 | 1 6m 4 1", B="4 4 1 1 | 2m 2m 5 5",
         melodie=("speeldoos", 75, 92, 58), melodie2=("oohs", 63, 79, 52), melodieB=("cello", 51, 67, 56),
         begeleiding=[("wals", "harp", 58, 34, _g(gain=0.6)), ("pad", "strijkers", 58, 26, _g(gain=0.35)),
                      ("bas", "contrabas", 39, "heel", 38, _g(gain=0.45))],
         intro=[("wals", "harp", 58, 30, _g(gain=0.6))], echo=("speeldoos", 1.5, 0.3, 12)),
    # The little houses: soup, hay, a red hood, seven towels.
    dict(naam="boek_huisjes", toon="C", modus="majeur", bpm=104, maat=4, seed=9106,
         A="1 4 1 5 | 1 4 5 1", B="6m 4 2m 5 | 6m 4 5 1",
         melodie=("blokfluit", 72, 89, 66), melodie2=("hakkebord", 67, 86, 66), melodieB=("fagot", 50, 67, 70),
         begeleiding=[("arp", "gitaar", 52, 0.5, "golf", 44, _g(gain=0.75)), ("bas", "pizz", 36, "kwart", 50, _g(gain=0.65)),
                      ("slag", "slagwerk", _zacht(TROM, 0.6), _g(gain=0.3))],
         vol=[("pad", "strijkers", 60, 30, _g(gain=0.35)), ("arp", "xylofoon", 79, 0.5, "op", 24, _g(gain=0.2))],
         intro=[("arp", "gitaar", 52, 0.5, "golf", 40, _g(gain=0.75))]),
    # The courtly tales: a minuet with one shoe.
    dict(naam="boek_hof", toon="A", modus="majeur", bpm=112, maat=3, seed=9107,
         A="1 5 6m 3m | 4 1 5 1", B="5 1 2m 6m | 4 2m 5 5",
         melodie=("viool", 69, 87, 68), melodie2=("hobo", 69, 86, 64), melodieB=("klavecimbel", 69, 88, 62),
         begeleiding=[("wals", "pizz", 61, 42, _g(gain=0.55)), ("bas", "cello", 45, "wals", 46, _g(gain=0.55)),
                      ("arp", "klavecimbel", 64, 0.5, "golf", 28, _g(gain=0.28)), ("slag", "slagwerk", [(0, TRIANGEL, 20), (2, TIK, 14)], _g(gain=0.22))],
         vol=[("pad", "strijkers", 61, 30, _g(gain=0.4)), ("arp", "glocken", 85, 1.0, "op", 22, _g(gain=0.2))],
         intro=[("wals", "pizz", 61, 38, _g(gain=0.55))]),
    # The water tales: the well, the bay. Round notes, a bubble now and then.
    dict(naam="boek_water", toon="D", modus="mixo", bpm=80, maat=4, seed=9108,
         A="1 7 4 1 | 1 7 4 5m", B="4 1 7 4 | 4 1 7 1",
         melodie=("ocarina", 69, 86, 64), melodie2=("klarinet", 62, 79, 64), melodieB=("marimba", 62, 81, 68),
         begeleiding=[("arp", "marimba", 50, 0.5, "golf", 38, _g(gain=0.55)), ("bas", "contrabas", 38, "kwint", 44, _g(gain=0.55)),
                      ("pad", "warmpad", 57, 28, _g(gain=0.35))],
         vol=[("arp", "kalimba", 74, 1.0, "neer", 28, _g(gain=0.28)), ("slag", "slagwerk", [(0, TOM_M, 20), (2.75, TIK, 18)], _g(gain=0.22))],
         intro=[("arp", "marimba", 50, 0.5, "golf", 34, _g(gain=0.55))], echo=("ocarina", 0.75, 0.3, 0)),
    # Guhland and De Klos: nothing is what it is. A tick that hops, a tune that looks behind itself.
    dict(naam="boek_wonder", toon="Bb", modus="lydisch", bpm=108, maat=4, seed=9109,
         A="1 2 1 2 | 6m 2 4 5", B="b3 4 b7 1 | b3 b6 5M 5M",
         melodie=("celesta", 74, 93, 66), melodie2=("fagot", 46, 63, 72), melodieB=("xylofoon", 70, 89, 64),
         begeleiding=[("bas", "pizz", 34, "kwart", 50, _g(gain=0.65)), ("ostinato", "pizz", 58, 34, _g(gain=0.4, figuur=(0, 7, 4, 7, 11), stap=0.5)),
                      ("slag", "slagwerk", TIKTAK, _g(gain=0.28, galm=0.3))],
         vol=[("arp", "speeldoos", 82, 0.5, "golf", 24, _g(gain=0.24)), ("pad", "strijkers", 58, 28, _g(gain=0.3))],
         intro=[("slag", "slagwerk", TIKTAK, _g(gain=0.28, galm=0.3))], echo=("celesta", 0.75, 0.25, 12)),
]

# ------------------------------------------------------------------------------------------------------------- town tunes
STEDEN = [
    # De Boekenlegger: a bench, a lamp, a story that everybody already knows.
    dict(naam="z9_boekenlegger_1", toon="G", modus="majeur", bpm=84, maat=4, seed=9201, leidmotief="A", klasse=BoekStuk,
         A="", B="4 1 2m 5 | 6m 4 2m 5",
         melodie=("klarinet", 64, 81, 66), melodie2=("accordeon", 62, 79, 60), melodieB=("viool", 64, 81, 62),
         begeleiding=[("arp", "gitaar", 55, 0.5, "golf", 44, _g(gain=0.75)), ("bas", "contrabas", 43, "kwint", 44, _g(gain=0.6)),
                      ("slag", "slagwerk", _zacht(BLAD, 0.9), _g(gain=0.26))],
         vol=[("pad", "strijkers", 59, 30, _g(gain=0.38))], intro=[("arp", "gitaar", 55, 0.5, "golf", 40, _g(gain=0.75))]),
    dict(naam="z9_boekenlegger_2", toon="Bb", modus="majeur", bpm=96, maat=3, seed=9202, kort=True,
         A="1 6m 4 5 | 1 6m 2m 5", B="4 1 4 5 | 3m 6m 2m 5",
         melodie=("mandoline", 65, 82, 64), melodie2=("ocarina", 70, 87, 60), melodieB=("celesta", 72, 91, 60),
         begeleiding=[("wals", "gitaar", 58, 38, _g(gain=0.7)), ("bas", "pizz", 34, "wals", 46, _g(gain=0.6)),
                      ("slag", "slagwerk", BLAD3, _g(gain=0.22))],
         intro=[("wals", "gitaar", 58, 34, _g(gain=0.7))]),
]


# ------------------------------------------------------------------------------------------------------------- the wolf
def _fase():
    """Phase 3 (the handkerchief): everything at once, tired and cosy: a choir that hums along, a horn, timpani."""
    return [("slag", "slagwerk", SLAG + [(0.75, HAT, 30), (2.75, HAT, 30), (3.75, SNARE, 40)], _g(gain=0.55, galm=0.2)),
            ("slag", "pauk", [(0, 38, 60), (2, 45, 54), (3.5, 45, 46)], _g(gain=0.55, galm=0.3)),
            ("ostinato", "tremolo", 62, 46, _g(gain=0.4, galm=0.4, figuur=(0, 7, 12, 7), stap=0.25)),
            ("pad", "koor", 62, 50, _g(gain=0.5, galm=0.5, n=4))]


# De Grote Boze Wolf: he sneaks (bassoon and tuba on tiptoe), he sniffs, he has a cold. Phase 2: wolf_oma, the same wolf knitting.
WOLF = dict(naam="wolf", toon="D", modus="mineur", bpm=116, maat=4, seed=9301, klasse=SlotStuk,
            A="1 1 4 5M | 1 6 4 5M", B="1 4 2d,6 5M,1 | 6 4 5M 5M",
            melodie=("fagot", 46, 63, 90), melodie2=("klarinet", 60, 77, 84),
            begeleiding=[("slag", "slagwerk", SLUIP, _g(gain=0.6, galm=0.25)), ("bas", "tuba", 38, "kwart", 58, _g(gain=0.75)),
                         ("ostinato", "pizz", 50, 50, _g(gain=0.55, figuur=(0, 0, 7, 0, 3, 0, 7, 12), stap=0.5))],
            vol=[("pad", "strijkers", 57, 42, _g(gain=0.45)), ("slag", "pauk", [(0, 38, 50), (2.5, 45, 40)], _g(gain=0.45))],
            verdubbel=("hoorn", 12, 0, 56, 0.5, 0.4), fase=_fase(), fase_dubbel=("hoorn", 12, 0, 60, 0.5, 0.4),
            fanfare=dict(lead="klarinet", koper="hoorn", glans="celesta", zacht=True, bpm=100))
# Phase 2: granny. Knitting needles, a harpsichord that is far too sweet, the bassoon still underneath.
OMA = dict(naam="wolf_oma", toon="F", modus="majeur", bpm=116, maat=4, seed=9302, klasse=SlotStuk,
           A="1 4 1 5 | 1 4 5 1", B="6m 2m 5 1 | 4 1 5 5",
           melodie=("klavecimbel", 65, 84, 82), melodie2=("hobo", 65, 82, 78),
           begeleiding=[("slag", "slagwerk", BREI, _g(gain=0.5, galm=0.2)), ("bas", "fagot", 41, "kwart", 60, _g(gain=0.65)),
                        ("ostinato", "klavecimbel", 60, 40, _g(gain=0.35, figuur=(0, 7, 4, 7), stap=0.5))],
           vol=[("pad", "strijkers", 60, 38, _g(gain=0.4)), ("slag", "slagwerk", [(0, KICK, 56), (2, KICK, 50)], _g(gain=0.5))],
           verdubbel=("viool", 12, 0, 50, 0.45, 0.4))


def _slotlied_baas(fase):
    """The loop of the wolf; its last phase has Het Slotlied with its end on a soft horn in the B part (he only wanted to hear how it ends)."""
    st = baas(dict(WOLF), fase=fase)
    if fase:
        st.spoor("slot_hoorn", "hoornsolo", 0.75, 0.5)
        g = st.grond + 48 + (12 if st.grond < 2 else 0)
        st.leidmotief("slot_hoorn", 10 * 4, 60, g)   # (2 bars of intro + 8 of A = the B part)
    return st


# ------------------------------------------------------------------------------------------------------------- stingers
def stinger_slotregel():
    """A closing line is back: the last two bars of Het Slotlied, WITH their last note, on celesta and clarinet; a page turns over (~6 s)."""
    st = SlotStuk("slotregel", "F", "majeur", 92, 4, seed=9401)
    st.zet_akkoorden(0, "2m 5 1 1")
    st.spoor("cel", "celesta", 0.8, 0.55)
    st.spoor("kla", "klarinet", 0.7, 0.45)
    st.spoor("harp", "harp", 0.6, 0.5)
    for i, k in enumerate((53, 57, 60, 65, 69, 72)):
        st.noot("harp", i * 0.12, 1.5, k, 44 + i * 3)
    t0 = 1.0
    for bar, beat, dur, g in st.LEIDMOTIEF[9:]:
        o, d = divmod(g, 7)
        k = 65 + st.schaal[d] + 12 * o
        t = t0 + ((bar - 2) * 4 + beat) * 0.75
        st.noot("kla", t, dur * 0.7, k, 80)
        st.noot("cel", t, dur * 0.7, k + 12, 66)
    eind = t0 + (4 + 2) * 0.75
    st.spoor("str", "strijkers", 0.55, 0.5)
    for k in (41, 53, 57, 60, 65, 69):
        st.noot("str", eind, 4, k, 52)
    st.spoor("glo", "glocken", 0.4, 0.6)
    for i, k in enumerate((77, 81, 84, 89, 93)):
        st.noot("glo", eind + i * 0.14, 1.6, k, 48)
    return st


def stinger_ezelsoor():
    """The dog-ear folds open: Het Slotlied from its beginning to its END, a music box, then everybody (~14 s)."""
    st = SlotStuk("ezelsoor", "D", "majeur", 88, 4, seed=9402)
    st.zet_akkoorden(0, "1 4 2m,6m 5,1 1")
    rek = 0.8
    st.spoor("doos", "speeldoos", 0.8, 0.55)
    st.spoor("str", "strijkers", 0.5, 0.5)
    st.spoor("flu", "fluit", 0.65, 0.5)
    st.spoor("hrn", "hoorn", 0.55, 0.5)
    for bar, beat, dur, g in st.LEIDMOTIEF:
        o, d = divmod(g, 7)
        k = 62 + st.schaal[d] + 12 * o
        t = (bar * 4 + beat) * rek
        st.noot("doos", t, dur * rek, k + 12, 62)
        if bar >= 2:
            st.noot("flu", t, dur * rek * 0.95, k + 12, 66)
            st.noot("hrn", t, dur * rek * 0.95, k, 50)
    for a, e, pcs, root in st.akkoorden:
        for n, pc in enumerate(pcs):
            st.noot("str", a * rek, (e - a) * rek, 50 + (pc - 50) % 12 + (12 if n == 2 else 0), 36 + int(a))
    eind = 14 * rek
    for k in (38, 50, 57, 62, 66, 69, 74):
        st.noot("str", eind, 5, k, 56)
    st.spoor("glo", "glocken", 0.42, 0.65)
    for i, k in enumerate((74, 78, 81, 86, 90, 93)):
        st.noot("glo", eind + i * 0.16, 2, k, 50)
    return st


STINGERS = [stinger_slotregel, stinger_ezelsoor]

GEBIED_NAMEN = [s["naam"] for s in GEBIEDEN]
STAD_NAMEN = [s["naam"] for s in STEDEN]
STINGER_NAMEN = [f.__name__.replace("stinger_", "") for f in STINGERS]


def _gebied(s):
    s = dict(s)
    s.setdefault("klasse", Stuk)
    return gebied(s)


def alle():
    """[(group, name, make(), render options)] for maak_muziek (via stukken.alle())."""
    l = []
    for s in GEBIEDEN:
        l.append(("gebied", s["naam"], (lambda s=s: _gebied(s)), {"galm": 3.2 if s.get("rustig") else 2.6, "rms": -25.0, "uitval": 2.0, "kwaliteit": 0.5}))
    for s in STEDEN:
        l.append(("stad", s["naam"], (lambda s=s: _gebied(s)), {"galm": 2.6, "rms": -25.0, "uitval": 2.0, "kwaliteit": 0.5}))
    lus = {"lus": True, "galm": 1.8, "rms": -21.0, "helder": 6500, "kwaliteit": 0.55}
    l.append(("baas", "wolf", (lambda: _slotlied_baas(False)), dict(lus)))
    l.append(("baas", "wolf_fase", (lambda: _slotlied_baas(True)), dict(lus, rms=-20.0, helder=7000)))
    l.append(("baas", "wolf_oma", (lambda: baas(dict(OMA))), dict(lus, rms=-21.5)))
    l.append(("fanfare", "wolf", (lambda: fanfare(dict(WOLF))), {"galm": 2.4, "rms": -21.0, "uitval": 0.6, "kwaliteit": 0.5}))
    for f in STINGERS:
        l.append(("stinger", f.__name__.replace("stinger_", ""), f, {"galm": 2.8, "rms": -21.0, "uitval": 0.8, "kwaliteit": 0.5}))
    return l


def main(deel):
    """Only these pieces (maak_muziek's word filter would also catch 'galmwolf')."""
    import os

    import maak_muziek as M
    from componist import schrijf_midi
    for groep, naam, maak, opties in alle():
        if deel and not any(d in naam for d in deel):
            continue
        mid = os.path.join(M.MIDI, groep, naam + ".mid")
        os.makedirs(os.path.dirname(mid), exist_ok=True)
        schrijf_midi(maak(), mid)
        print(M.render_een((groep, naam, mid, opties)), flush=True)


if __name__ == "__main__":
    import sys
    main(sys.argv[1:])
