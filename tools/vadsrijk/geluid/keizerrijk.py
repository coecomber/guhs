"""
z11-leven: the music of zone 11, Het Keizerrijk (SPELEN11 9, BOUWPLAN11 4.1/4.2 E, VERHAAL11 r1_8 + r3_8). World rule: further in (east)
= slower and lower; THE GUH THEME (componist.Stuk.LEIDMOTIEF) comes back only in the finale. Grey land has no music at all (its sound is
ambience: keizerrijk_sfeer.py); freed land gets it back per player (zone11.leven.Z11Leven picks the variant on the client).

Motifs of the zone:
  STIL    "Stilleveen zingt": the village song the Leegkraaien stole (r1_8), a waltz in 3/4; Stilleveen's town tune and the disc.
  MO      Muzikant Mo's song (zone 7, Z7RaidMo.LIED, eighth notes): the city's tune once ring III is free (Grauwhoven, the toeters).
  KEIZER  the motif of the Keizer: minor, slow, a hungry line that falls and grabs; the finale's first phase.
  (WERK and SLAAP of zone 10, holleberg.py: the miners' "Een, twee, hak!" on a draisine; the kitchen cat's music box in the finale.)

Pieces (group/name -> sounds/vadsrijk/muziek/<group>/<name>.ogg):
  stad/    zone11_<dorp>_1 (each village its own song: accordion + fluitje), zone11_dorpsfeest (the shared _2 of every village: the evening
           dance), zone11_stilleveen_stil (Stilleveen before r1_8: a fiddle without strings), zone11_stilleveen_zingt_1 (its song back),
           zone11_wachtrijplein_1/_2 (Grauwhoven freed: Mo's song as the Wachtrijpolonaise and as a waltz)
  gebied/  keizerrijk_akkers (land I freed), keizerrijk_gordel (land II freed: birds and, far away, the miners on a draisine),
           keizerrijk_stad (land III freed: variations on Mo), keizerrijk_trap (land IV freed: a soft choir without words, up the stairs),
           keizerrijk_schaal (the Schaal after the finale: the guh theme, softly)
  baas/    kudde, grote_pomp, stempelkolos, vingerwacht (field bosses), camembert, mascarpone, pecorino (the raid's quartet), keizer (the
           finale, phase 1), each + _fase; camembert_gesmolten (Camembert's phase 3), keizer_oog, keizer_maag, keizer_pootje (finale 2-4)
  fanfare/ the same 8
  finale/  zone11_gave (the music box finds the guh theme, the towns of every zone join layer by layer), zone11_bloeiwegen (the theme with
           everything), zone11_aftiteling (the theme + a medley), zone11_na (after the credits: a campfire and a fluitje)
  schijf/  stilleveen_zingt (r1_8), goedemorgen_grauwhoven (r3_8)
  zone11/  radio (the Radio Guh jingle at 08:00)

Render only these (the SoundFont: GUHS_SF2, see maak_muziek.py), from the project root:  python tools/vadsrijk/geluid/keizerrijk.py [part of a name]
"""
import random

from componist import Stuk
from holleberg import (BEKKEN, BREI3, HAT, KICK, KLAP, KOEBEL, OPENHAT, RIDEBEL, SNARE, STOK, TAK, TIK, TOM_L, TRIANGEL, CLAVES, SLAAP, WERK,
                       WerkStuk, _fase, _g, _key, drone, slaap, weg, werk)
from vormen import baas, fanfare, gebied

# ------------------------------------------------------------------------------------------------------------------- motifs
# (bar, beat, dur, scale degree)
STIL = [
    (0, 0, 1, 0), (0, 1, 1, 2), (0, 2, 1, 4),
    (1, 0, 2, 5), (1, 2, 1, 4),
    (2, 0, 1, 3), (2, 1, 1, 2), (2, 2, 1, 1),
    (3, 0, 3, 2),
    (4, 0, 1, 0), (4, 1, 1, 2), (4, 2, 1, 4),
    (5, 0, 2, 7), (5, 2, 1, 6),
    (6, 0, 1, 5), (6, 1, 1, 4), (6, 2, 1, 1),
    (7, 0, 3, 0),
]
STIL_AKK = "1 4 2m 5 | 1 6m 4,5 1"
# Muzikant Mo's song (Z7RaidMo.LIED): semitones from the tonic (12 = tonic), -1 = rest, one eighth note per step, 8 bars of 4/4
MO = [12, 14, 16, 12, 16, 17, 19, -1, 19, 21, 19, 17, 16, 12, -1, -1,
      12, 14, 16, 12, 9, 12, 14, -1, 14, 16, 14, 12, 11, 12, -1, -1,
      19, 19, 21, 19, 17, 16, 17, -1, 16, 16, 17, 16, 14, 12, 14, -1,
      12, 14, 16, 12, 16, 17, 19, 24, 23, 21, 19, 17, 16, 14, 12, -1]
MO_AKK = "1 4 5 1 | 1 4 5 1"
# the Keizer: a hungry line that falls, grabs once (bar 3) and lands low
KEIZER = [
    (0, 0, 1.5, 4), (0, 1.5, .5, 3), (0, 2, 2, 2),
    (1, 0, 1, 1), (1, 1, 1, 2), (1, 2, 2, -1),
    (2, 0, 1.5, 4), (2, 1.5, .5, 5), (2, 2, 1, 4), (2, 3, 1, 3),
    (3, 0, 4, 0),
]


class KeizerStuk(Stuk):
    """A piece (4/4, minor) whose leitmotif is the Keizer's."""
    LEIDMOTIEF = KEIZER
    LEIDMOTIEF_AKKOORDEN = "1 5M 6 1"


class StilStuk(Stuk):
    """Stilleveen's song as the leitmotif (3/4: leidmotief() is 4/4, so the song is placed by stil())."""


def leg(st, spoor, start, rond, vel, motief, rek=1.0, legato=0.95, maat=None):
    """A (bar, beat, dur, degree) motif from 'start' around key 'rond' (its tonic); 'maat' = beats per bar of the motif."""
    m = maat or st.maat
    for bar, beat, dur, g in motief:
        st.noot(spoor, start + (bar * m + beat) * rek, dur * rek * legato, _key(st, g, rond), vel + (6 if beat == 0 else 0))


def stil(st, spoor, start, rond, vel, rek=1.0, legato=0.92):
    leg(st, spoor, start, rond, vel, STIL, rek, legato, maat=3)


def mo(st, spoor, start, rond, vel, rek=1.0, legato=0.9, van=0, tot=64):
    """Mo's song from 'start' (rond = its tonic key): one eighth per step, rests skipped; a held note grows over the rests after it."""
    for i in range(van, min(tot, len(MO))):
        s = MO[i]
        if s < 0:
            continue
        lang = 1
        while i + lang < len(MO) and MO[i + lang] < 0 and lang < 3:
            lang += 1
        st.noot(spoor, start + (i - van) * 0.5 * rek, lang * 0.5 * rek * legato, rond + s - 12, vel + (6 if i % 8 == 0 else 0))


def _secties(st):
    """Start beats of the sections of vormen.gebied: intro 2 bars, A, A2, B, A3 (8 each)."""
    B = st.maat
    return {"A": 2 * B, "A2": 10 * B, "B": 18 * B, "A3": 26 * B}


def _gebied(s, extra=None):
    s = dict(s)
    s.setdefault("klasse", Stuk)
    st = gebied(s)
    if extra:
        extra(st)
    return st


def vals(st, seed, kans=0.12, sporen=None):
    """Out of tune: a few melody notes a semitone off (decided per note: the loop and its fase loop are off at the same spots)."""
    for naam, sp in st.sporen.items():
        if sporen and naam not in sporen or not sporen and not naam.startswith(("melodie_", "dubbel_")):
            continue
        uit = []
        for s, d, k, v in sp[3]:
            r = random.Random(hash((round(s, 3), k % 12, seed)))
            uit.append((s, d, k + (r.choice((-1, 1)) if r.random() < kans else 0), v))
        sp[3][:] = uit
    return st


# ------------------------------------------------------------------------------------------------------------- town tunes
FLUIT = ("fluitje", 74, 91, 64, 0.75, 0.4)
STEDEN = [
    # Zuchtdorp: the first village you free; a march that sighs on beat four and then laughs about it
    dict(naam="zone11_zuchtdorp_1", toon="F", modus="majeur", bpm=100, maat=4, seed=11101,
         A="1 4 1 5 | 1 4 5 1", B="6m 4 1 5 | 2m 5 1 1",
         melodie=("accordeon", 62, 79, 66), melodie2=FLUIT, melodieB=("accordeon", 62, 79, 62),
         begeleiding=[("bas", "contrabas", 41, "kwart", 46, _g(gain=0.6)), ("wals", "gitaar", 55, 28, _g(gain=0.4)),
                      ("slag", "slagwerk", [(0, KICK, 34), (2, KICK, 30), (3, HAT, 26), (3.5, TAK, 24)], _g(gain=0.3, galm=0.25))],
         vol=[("tegen", "fagot", 50, 36, _g(gain=0.4))],
         intro=[("bas", "contrabas", 41, "kwart", 40, _g(gain=0.6))], echo=("fluitje", 1.0, 0.2, 12)),
    # Grauwbroek: frogs and ditches; a hopping 3/4 on ocarina, a marimba that plops
    dict(naam="zone11_grauwbroek_1", toon="D", modus="majeur", bpm=126, maat=3, seed=11102,
         A="1 5 1 4 | 1 5 4,5 1", B="4 1 2m 5 | 4 1 5 1",
         melodie=("ocarina", 67, 84, 64), melodie2=("accordeon", 62, 79, 60), melodieB=FLUIT,
         begeleiding=[("wals", "accordeon", 57, 28, _g(gain=0.42)), ("bas", "contrabas", 38, "wals", 42, _g(gain=0.55)),
                      ("arp", "marimba", 62, 1.0, "op", 26, _g(gain=0.35))],
         vol=[("slag", "slagwerk", BREI3, _g(gain=0.25, galm=0.25))],
         intro=[("arp", "marimba", 62, 1.0, "op", 24, _g(gain=0.35))]),
    # Mageroord: the village that was thinnest eats again: a polka with a tuba that has had seconds
    dict(naam="zone11_mageroord_1", toon="Bb", modus="majeur", bpm=124, maat=4, seed=11104,
         A="1 5 5 1 | 1 4 5 1", B="4 1 5 1 | 4 1 5,1 1",
         melodie=FLUIT, melodie2=("accordeon", 62, 79, 64), melodieB=("klarinet", 62, 79, 62),
         begeleiding=[("bas", "tuba", 34, "kwint", 54, _g(gain=0.65)), ("wals", "accordeon", 58, 30, _g(gain=0.42)),
                      ("slag", "slagwerk", [(0, KICK, 40), (1, SNARE, 24), (2, KICK, 36), (3, SNARE, 26)], _g(gain=0.32, galm=0.2))],
         vol=[("arp", "glocken", 82, 1.0, "neer", 22, _g(gain=0.22, galm=0.5))],
         intro=[("bas", "tuba", 34, "kwint", 48, _g(gain=0.65))]),
    # Holle Hoeve: the farm; a two-step on a recorder over a strummed guitar
    dict(naam="zone11_holle_hoeve_1", toon="G", modus="majeur", bpm=96, maat=4, seed=11105,
         A="1 1 4 1 | 1 4 5 1", B="4 4 1 6m | 2m 5 1 1",
         melodie=("blokfluit", 72, 88, 62), melodie2=("accordeon", 62, 79, 62), melodieB=FLUIT,
         begeleiding=[("wals", "gitaar", 55, 32, _g(gain=0.45)), ("bas", "contrabas", 43, "kwart", 44, _g(gain=0.55)),
                      ("slag", "slagwerk", [(0, KICK, 30), (1.5, CLAVES, 22), (2, KICK, 28), (3.5, CLAVES, 22)], _g(gain=0.28, galm=0.25))],
         vol=[("pad", "warmpad", 59, 22, _g(gain=0.3))],
         intro=[("wals", "gitaar", 55, 28, _g(gain=0.45))]),
    # Kruimelkuil: the orchard; a waltz with crumbs (glockenspiel) and bees (the accordion's tremble)
    dict(naam="zone11_kruimelkuil_1", toon="C", modus="majeur", bpm=92, maat=3, seed=11106,
         A="1 6m 4 5 | 1 4 5 1", B="4 1 6m 5 | 4 1 5 1",
         melodie=FLUIT, melodie2=("accordeon", 62, 79, 60), melodieB=("glocken", 76, 93, 44),
         begeleiding=[("wals", "accordeon", 55, 28, _g(gain=0.42)), ("bas", "contrabas", 36, "wals", 40, _g(gain=0.55))],
         vol=[("arp", "harp", 60, 1.0, "op", 26, _g(gain=0.35))],
         intro=[("wals", "accordeon", 55, 24, _g(gain=0.42))], echo=("glocken", 1.5, 0.18, 12)),
    # the shared evening dance of every village (their _2): the dorpsfeest of SPELEN11 10.1, accordion first, the fluitje answers
    dict(naam="zone11_dorpsfeest", toon="Eb", modus="majeur", bpm=112, maat=4, seed=11107,
         A="1 4 5 1 | 6m 4 5 1", B="4 5 3m 6m | 2m 5 1 1",
         melodie=("accordeon", 63, 80, 68), melodie2=FLUIT, melodieB=("accordeon", 63, 80, 64),
         begeleiding=[("bas", "tuba", 39, "kwint", 50, _g(gain=0.6)), ("wals", "gitaar", 55, 30, _g(gain=0.42)),
                      ("slag", "slagwerk", [(0, KICK, 42), (1, KLAP, 26), (2, KICK, 38), (3, KLAP, 28), (3.5, HAT, 20)], _g(gain=0.33, galm=0.25))],
         vol=[("tegen", "klarinet", 58, 40, _g(gain=0.4)), ("arp", "marimba", 67, 0.5, "golf", 24, _g(gain=0.3))],
         intro=[("slag", "slagwerk", [(0, KICK, 42), (1, KLAP, 26), (2, KICK, 38), (3, KLAP, 28)], _g(gain=0.33, galm=0.25))]),
    # Stilleveen before r1_8: Muzikant Strijk's fiddle without strings; an accordion that waits, a bowed hum, almost nothing
    dict(naam="zone11_stilleveen_stil", toon="A", modus="majeur", bpm=72, maat=3, seed=11108, rustig=True, kort=True,
         A="1 4 1 5 | 1 4 5 1", B="6m 4 1 5 | 4 1 5 5",
         melodie=("accordeon", 57, 74, 46, 0.7, 0.5), melodie2=("oohs", 57, 72, 40, 0.7, 0.55), melodieB=("accordeon", 57, 74, 42, 0.7, 0.5),
         begeleiding=[("pad", "strijkers", 57, 20, _g(gain=0.3, galm=0.55)), ("bas", "pizz", 45, "heel", 34, _g(gain=0.45))],
         intro=[("pad", "strijkers", 57, 18, _g(gain=0.3, galm=0.55))]),
]
# Stilleveen with its song back (r1_8): the fiddle has strings again (made of the crows' songs), the village sings the B part
STILLEVEEN = dict(naam="zone11_stilleveen_zingt_1", toon="A", modus="majeur", bpm=104, maat=3, seed=11103,
                  A=STIL_AKK, B="4 1 2m 5 | 4 1 5 1",
                  melodie=("viool", 69, 86, 66), melodie2=("accordeon", 64, 81, 64), melodieB=("oohs", 57, 72, 60, 0.85, 0.5),
                  begeleiding=[("wals", "accordeon", 57, 30, _g(gain=0.42)), ("bas", "contrabas", 45, "wals", 44, _g(gain=0.55))],
                  vol=[("arp", "harp", 64, 1.0, "op", 26, _g(gain=0.32)), ("pad", "oohs", 57, 22, _g(gain=0.3))],
                  intro=[("wals", "accordeon", 57, 26, _g(gain=0.42))], echo=FLUIT[:1] + (1.5, 0.22, 12))
# Grauwhoven freed: Mo's song as the Wachtrijpolonaise (toeters, a snare that stamps GOED ZO) and as a slow waltz on the accordion
WACHTRIJ = [
    dict(naam="zone11_wachtrijplein_1", toon="F", modus="majeur", bpm=108, maat=4, seed=11111,
         A=MO_AKK, B="4 1 5 1 | 4 1 5,1 1",
         melodie=("trompet", 65, 82, 66), melodie2=("klarinet", 65, 82, 62), melodieB=("trompet", 65, 82, 62),
         begeleiding=[("bas", "tuba", 41, "kwint", 54, _g(gain=0.65)), ("wals", "koper", 57, 32, _g(gain=0.38)),
                      ("slag", "slagwerk", [(0, KICK, 46), (1, SNARE, 30), (1.5, SNARE, 20), (2, KICK, 42), (3, SNARE, 34)], _g(gain=0.35, galm=0.2))],
         vol=[("arp", "glocken", 77, 1.0, "neer", 22, _g(gain=0.22))],
         intro=[("slag", "slagwerk", [(0, KICK, 46), (1, SNARE, 30), (2, KICK, 42), (3, SNARE, 34)], _g(gain=0.35, galm=0.2))]),
    dict(naam="zone11_wachtrijplein_2", toon="D", modus="majeur", bpm=92, maat=4, seed=11112,
         A=MO_AKK, B="6m 4 1 5 | 4 1 5 1",
         melodie=("accordeon", 62, 79, 62), melodie2=FLUIT, melodieB=("klarinet", 62, 79, 58),
         begeleiding=[("wals", "gitaar", 55, 28, _g(gain=0.42)), ("bas", "contrabas", 38, "kwart", 42, _g(gain=0.55))],
         vol=[("pad", "warmpad", 57, 22, _g(gain=0.3))],
         intro=[("wals", "gitaar", 55, 24, _g(gain=0.42))]),
]


def mo_in(*secties, oktaaf=0, sporen=None):
    """Mo's song in these sections (on the section's melody track), instead of the generated melody."""
    def doe(st):
        S = _secties(st)
        for sec in secties:
            a = S[sec]
            for naam, sp in list(st.sporen.items()):
                if naam.startswith("melodie_") and any(a <= n[0] < a + 8 * st.maat for n in sp[3]) and (not sporen or naam in sporen):
                    weg(st, naam, a, a + 8 * st.maat)
                    mo(st, naam, a, st.dichtstbij(66 + oktaaf, [st.grond]), 62)
                    break
        return st
    return doe


def stil_in(*secties):
    def doe(st):
        S = _secties(st)
        for sec in secties:
            a = S[sec]
            for naam, sp in list(st.sporen.items()):
                if naam.startswith("melodie_") and any(a <= n[0] < a + 8 * st.maat for n in sp[3]):
                    weg(st, naam, a, a + 8 * st.maat)
                    stil(st, naam, a, st.dichtstbij(66 if "oohs" not in naam else 60, [st.grond]), 62)
                    break
        return st
    return doe


# ------------------------------------------------------------------------------------------------------------- area themes
GEBIEDEN = [
    # land I freed: the fields smell of soup again; a fluitje over an accordion that breathes slowly, a harp, a few birds (glocken)
    dict(naam="keizerrijk_akkers", toon="C", modus="majeur", bpm=80, maat=3, seed=11201, rustig=True, kort=True,
         A="1 4 1 5 | 1 6m 4,5 1", B="4 1 6m 5 | 4 1 5 1",
         melodie=("fluitje", 74, 91, 52, 0.7, 0.5), melodie2=("accordeon", 62, 79, 46), melodieB=("blokfluit", 72, 88, 48),
         begeleiding=[("pad", "accordeon", 55, 20, _g(gain=0.3, galm=0.5)), ("bas", "contrabas", 36, "heel", 32, _g(gain=0.45)),
                      ("arp", "harp", 60, 1.0, "op", 24, _g(gain=0.32, galm=0.55))],
         vol=[("arp", "glocken", 84, 1.5, "neer", 16, _g(gain=0.16, galm=0.7))],
         intro=[("arp", "harp", 60, 1.0, "op", 22, _g(gain=0.32, galm=0.55))], echo=("fluitje", 1.5, 0.2, 12)),
    # land II freed: silence, birds, and far away the miners on a draisine: "Een, twee, hak!" (zone 10's work song) once, in B
    dict(naam="keizerrijk_gordel", toon="D", modus="majeur", bpm=88, maat=4, seed=11202, rustig=True, kort=True, leidmotief="B", klasse=WerkStuk,
         A="1 4 1 5 | 1 4 5 1", B="",
         melodie=("klarinet", 62, 79, 44, 0.65, 0.55), melodie2=("fluit", 67, 84, 40), melodieB=("oohs", 50, 64, 54, 0.8, 0.6),
         begeleiding=[("pad", "warmpad", 57, 18, _g(gain=0.3, galm=0.6)), ("bas", "pizz", 38, "heel", 30, _g(gain=0.4))],
         vol=[("slag", "slagwerk", [(0, TOM_L, 24), (3, KOEBEL, 26)], _g(gain=0.25, galm=0.6)), ("bas", "tuba", 38, "kwint", 34, _g(gain=0.4))],
         intro=[("pad", "warmpad", 57, 16, _g(gain=0.3, galm=0.6))]),
    # land III freed: the toeters of the city play variations on Mo's song (B is the song itself, softly)
    dict(naam="keizerrijk_stad", toon="Bb", modus="majeur", bpm=90, maat=4, seed=11203, rustig=True, kort=True,
         A="1 4 6m 5 | 1 4 5 1", B=MO_AKK,
         melodie=("hoorn", 58, 75, 50), melodie2=("klarinet", 62, 79, 46), melodieB=("trompet", 62, 79, 46, 0.6, 0.6),
         begeleiding=[("pad", "koper", 53, 18, _g(gain=0.28, galm=0.55)), ("bas", "tuba", 34, "heel", 34, _g(gain=0.45)),
                      ("arp", "vibrafoon", 65, 1.0, "golf", 22, _g(gain=0.28, galm=0.55))],
         vol=[("pad", "strijkers", 58, 22, _g(gain=0.3))],
         intro=[("pad", "koper", 53, 16, _g(gain=0.28, galm=0.55))]),
    # land IV freed: a soft choir without words, the stairs up (the arpeggios climb, the key is low and slow)
    dict(naam="keizerrijk_trap", toon="E", modus="majeur", bpm=62, maat=3, seed=11204, rustig=True, kort=True,
         A="1 4 6m 5 | 1 4 5 1", B="6m 4 1 5 | 2m 4 5 5",
         melodie=("oohs", 52, 67, 52, 0.85, 0.6), melodie2=("koor", 52, 67, 48, 0.75, 0.6), melodieB=("oohs", 55, 71, 50, 0.85, 0.6),
         begeleiding=[("pad", "strijkers", 52, 20, _g(gain=0.35, galm=0.6)), ("bas", "contrabas", 40, "heel", 30, _g(gain=0.4)),
                      ("arp", "harp", 59, 1.0, "op", 22, _g(gain=0.3, galm=0.6))],
         vol=[("arp", "celesta", 76, 1.0, "op", 14, _g(gain=0.18, galm=0.7))],
         intro=[("arp", "harp", 59, 1.0, "op", 20, _g(gain=0.3, galm=0.6))]),
    # the Schaal after the finale: THE GUH THEME, softly, on celesta and strings (the first time it is heard in the zone outside the finale)
    dict(naam="keizerrijk_schaal", toon="G", modus="majeur", bpm=76, maat=4, seed=11205, rustig=True, kort=True, leidmotief="A",
         A="", B="4 1 6m 5 | 4 1 5 1",
         melodie=("celesta", 72, 91, 50), melodie2=("fluit", 67, 84, 46), melodieB=("strijkers", 60, 77, 44),
         begeleiding=[("pad", "warmpad", 55, 20, _g(gain=0.32, galm=0.6)), ("bas", "contrabas", 43, "heel", 30, _g(gain=0.4)),
                      ("arp", "harp", 62, 1.0, "op", 24, _g(gain=0.3, galm=0.6))],
         vol=[("pad", "oohs", 59, 20, _g(gain=0.28))],
         intro=[("arp", "harp", 62, 1.0, "op", 22, _g(gain=0.3, galm=0.6))], echo=("celesta", 1.5, 0.2, 12)),
]
EXTRA_GEBIED = {"keizerrijk_stad": mo_in("B", sporen=("melodie_trompet",))}


# ------------------------------------------------------------------------------------------------------------- bosses
BAZEN = [
    # De Uitgeholde Kudde: a shepherd's pipe that is out of tune (vals()), sheep bells on the beat, a hollow drone
    dict(naam="kudde", toon="A", modus="dorisch", bpm=132, maat=3, seed=11401,
         A="1 7 4 1 | 1 4 7 5m", B="4 4 1 1 | 7 4 5m 5m",
         melodie=("panfluit", 67, 84, 88), melodie2=("blokfluit", 72, 88, 84),
         begeleiding=[("bas", "contrabas", 45, "wals", 58, _g(gain=0.75)), ("slag", "slagwerk", [(0, KOEBEL, 50), (1, TAK, 30), (2, KOEBEL, 40)], _g(gain=0.45)),
                      ("ostinato", "pizz", 57, 46, _g(gain=0.45, figuur=(0, 7, 12), stap=1.0))],
         vol=[("pad", "oohs", 57, 40, _g(gain=0.4)), ("slag", "taiko", [(0, 45, 62)], _g(gain=0.4))],
         verdubbel=("fluitje", 12, 0, 46, 0.4, 0.4), fase=_fase(drie=True), fase_dubbel=("hobo", 12, 0, 56, 0.5, 0.35),
         fanfare=dict(lead="panfluit", glans="glocken", zacht=True, bpm=100)),
    # De Grote Pomp: tubas in a yes-rhythm (JA - ja, JA - ja: the Pompknechten nod), slurping trombones
    dict(naam="grote_pomp", toon="C", modus="harm", bpm=118, maat=4, seed=11402,
         A="1 1 6 5M | 1 4 5M 1", B="4 4 1 1 | 6 2d 5M 5M",
         melodie=("tuba", 38, 55, 94), melodie2=("trombone", 48, 65, 90),
         begeleiding=[("bas", "tuba", 36, "kwint", 66, _g(gain=0.8)), ("slag", "slagwerk", [(0, KICK, 82), (1, KLAP, 40), (2, KICK, 74), (3, KLAP, 44)], _g(gain=0.55, galm=0.2)),
                      ("ostinato", "trombone", 48, 50, _g(gain=0.45, figuur=(0, 0), stap=2.0))],
         vol=[("pad", "koper", 52, 44, _g(gain=0.45)), ("slag", "pauk", [(0, 36, 60), (2, 36, 50)], _g(gain=0.45))],
         verdubbel=("fagot", 12, 0, 58, 0.5, 0.3), fase=_fase(),
         fanfare=dict(lead="tuba", koper="trombone", glans="glocken")),
    # De Stempelkolos: a typewriter as the drums (typemachine()), a stamp on every bar line, a harpsichord that files forms
    dict(naam="stempelkolos", toon="F", modus="mineur", bpm=138, maat=4, seed=11403,
         A="1 5m 1 5m | 4 1 5M 1", B="6 7 1 1 | 4 6 5M 5M",
         melodie=("klavecimbel", 65, 84, 88), melodie2=("fagot", 46, 63, 86),
         begeleiding=[("bas", "contrabas", 41, "kwint", 62, _g(gain=0.75)), ("slag", "slagwerk", [(0, KICK, 86), (0, TOM_L, 70)], _g(gain=0.6, galm=0.2)),
                      ("ostinato", "pizz", 53, 46, _g(gain=0.45, figuur=(0, 7, 12, 7), stap=0.5))],
         vol=[("pad", "strijkers", 60, 40, _g(gain=0.4)), ("slag", "pauk", [(0, 41, 56)], _g(gain=0.45))],
         verdubbel=("xylofoon", 12, 0, 50, 0.4, 0.3), fase=_fase(),
         fanfare=dict(lead="klavecimbel", glans="glocken", bpm=120)),
    # De Vingerwacht: five instruments, one per Finger, taking the melody bar by bar (vingers()); the fanfare is ONE chord of all five
    dict(naam="vingerwacht", toon="E", modus="dorisch", bpm=108, maat=4, seed=11404,
         A="1 7 4 1 | 1 4 7 5m", B="4 4 7 7 | 4 7 5M 5M",
         melodie=("hobo", 64, 81, 90), melodie2=("klarinet", 62, 79, 86),
         begeleiding=[("bas", "contrabas", 40, "kwart", 60, _g(gain=0.8)), ("slag", "taiko", [(0, 45, 70), (2, 45, 56), (3, 45, 48)], _g(gain=0.55)),
                      ("pad", "strijkers", 59, 40, _g(gain=0.4))],
         vol=[("slag", "pauk", [(0, 40, 58), (2, 35, 50)], _g(gain=0.45)), ("arp", "harp", 64, 0.5, "golf", 34, _g(gain=0.35))],
         fase=_fase(), fase_dubbel=("trompet", 12, 0, 56, 0.5, 0.35),
         fanfare=dict(lead="trompet", koper="hoorn", glans="buisklok")),
    # ---- the raid: Het Hof van Nooitgenoeg, a string quartet far too deftig that goes out of tune further every part
    # Kamerheer Camembert (De Loketzaal): a minuet with a stamp on every bar line; his phase 3 = camembert_gesmolten (slower, melting)
    dict(naam="camembert", toon="D", modus="majeur", bpm=112, maat=3, seed=11411,
         A="1 5 1 4 | 1 4 5 1", B="6m 3m 4 1 | 2m 5 1 5",
         melodie=("viool", 67, 86, 88), melodie2=("cello", 50, 67, 84),
         begeleiding=[("wals", "strijkers", 57, 40, _g(gain=0.45)), ("bas", "pizz", 38, "wals", 56, _g(gain=0.7)),
                      ("slag", "slagwerk", [(0, KICK, 70), (0, KLAP, 50)], _g(gain=0.45, galm=0.25))],
         vol=[("tegen", "cello", 50, 46, _g(gain=0.45)), ("arp", "klavecimbel", 69, 0.5, "golf", 34, _g(gain=0.3))],
         verdubbel=("viool", 12, 0, 46, 0.4, 0.3), fase=_fase(drie=True),
         fanfare=dict(lead="viool", glans="celesta", zacht=True, bpm=100)),
    # Sleutelmeester Mascarpone (De Kale Kerker): the quartet out of tune, keys jingling, Brie's cheese horn far away (kaastoeter())
    dict(naam="mascarpone", toon="Bb", modus="mixo", bpm=120, maat=3, seed=11412,
         A="1 7 4 1 | 1 4 7 1", B="4 4 1 1 | 7 2m 5 5",
         melodie=("viool", 65, 84, 88), melodie2=("cello", 48, 65, 84),
         begeleiding=[("wals", "strijkers", 58, 40, _g(gain=0.45)), ("bas", "pizz", 34, "wals", 56, _g(gain=0.7)),
                      ("slag", "slagwerk", [(0, TRIANGEL, 34), (0.5, HAT, 26), (1, TRIANGEL, 28), (2, OPENHAT, 24)], _g(gain=0.4, galm=0.3))],
         vol=[("tegen", "cello", 48, 46, _g(gain=0.45))],
         fase=_fase(drie=True), fase_dubbel=("trompet", 12, 0, 54, 0.5, 0.4),
         fanfare=dict(lead="viool", koper="trompet", glans="glocken", bpm=100)),
    # Opper-Grijper Pecorino (De Troondeur): the quartet over the low grinding bass of the spinning (spinnen()); phase 3 every string scrapes
    dict(naam="pecorino", toon="C", modus="mineur", bpm=96, maat=4, seed=11413,
         A="1 6 7 1 | 1 4 5m 1", B="6 7 1 1 | 4 6 5M 5M",
         melodie=("viool", 62, 81, 90), melodie2=("cello", 48, 65, 88),
         begeleiding=[("bas", "contrabas", 36, "kwart", 62, _g(gain=0.8)), ("ostinato", "strijkers", 55, 44, _g(gain=0.45, figuur=(0, 3, 7, 3), stap=0.5)),
                      ("slag", "slagwerk", [(0, KICK, 76), (2, KICK, 66), (3.5, SNARE, 40)], _g(gain=0.5, galm=0.2))],
         vol=[("pad", "koor", 55, 44, _g(gain=0.42)), ("slag", "pauk", [(0, 36, 60)], _g(gain=0.45))],
         verdubbel=("viool", 12, 0, 48, 0.45, 0.3),
         fase=_fase(extra=[("ostinato", "snelstrijk", 48, 56, _g(gain=0.55, figuur=(0, 1, 0, 1), stap=0.125))]),
         fanfare=dict(lead="viool", koper="hoorn", glans="klokken")),
    # ---- the finale: De Grauwe Keizer-Mika, phase 1 De Greep: the Keizer's motif, minor, slow, the grinding bass of the spinning
    dict(naam="keizer", toon="G", modus="harm", bpm=72, maat=4, seed=11421, klasse=KeizerStuk,
         A="1 5M 6 1 | 1 5M 6 1", B="6 4 5M 1 | 6 2d 5M 5M",
         melodie=("hoorn", 50, 67, 92), melodie2=("cello", 46, 63, 88),
         begeleiding=[("bas", "contrabas", 31, "heel", 66, _g(gain=0.85)), ("slag", "pauk", [(0, 31, 70), (2, 38, 52)], _g(gain=0.55, galm=0.4)),
                      ("pad", "koor", 55, 44, _g(gain=0.45, galm=0.5))],
         vol=[("ostinato", "tremolo", 55, 42, _g(gain=0.4, figuur=(0, 1, 0, -1), stap=0.25)), ("slag", "taiko", [(0, 45, 62), (3, 45, 44)], _g(gain=0.45))],
         verdubbel=("tuba", -12, 0, 62, 0.5, 0.3), fase=_fase(), fase_dubbel=("koper", 12, 0, 60, 0.5, 0.35),
         fanfare=dict(lead="speeldoos", glans="celesta", zacht=True, bpm=84)),
]
# Camembert melting (raid phase 3): the minuet slower, softer, the notes sinking at their ends (no fase, no fanfare of its own)
GESMOLTEN = dict(BAZEN[4], naam="camembert_gesmolten", bpm=70, seed=11411,
                 begeleiding=[("wals", "strijkers", 57, 32, _g(gain=0.42, galm=0.5)), ("bas", "pizz", 38, "wals", 44, _g(gain=0.6))],
                 vol=[("pad", "warmpad", 57, 26, _g(gain=0.35))])
# finale phase 2, Het Oog: glass (the motif on celesta and crystal; a glass pad; nothing low)
OOG = dict(naam="keizer_oog", toon="G", modus="harm", bpm=72, maat=4, seed=11422, klasse=KeizerStuk,
           A="1 5M 6 1 | 1 5M 6 1", B="6 4 5M 1 | 6 2d 5M 5M",
           melodie=("celesta", 72, 91, 86), melodie2=("kristal", 72, 88, 80, 0.7, 0.6),
           begeleiding=[("pad", "glaspad", 60, 40, _g(gain=0.45, galm=0.65)), ("arp", "glocken", 79, 0.5, "golf", 36, _g(gain=0.35, galm=0.6)),
                        ("ostinato", "vibrafoon", 67, 40, _g(gain=0.35, figuur=(0, 7, 12, 7), stap=0.5))],
           vol=[("arp", "kristal", 84, 0.25, "neer", 26, _g(gain=0.25, galm=0.7)), ("pad", "halopad", 55, 30, _g(gain=0.35))])
# finale phase 3, De Lege Maag: the Greep's music, but the instruments fall away one by one (wegvallen())
MAAG = dict(BAZEN[-1], naam="keizer_maag", seed=11421)
LAATSTE = (BAZEN[-1], OOG)


def vingers(st):
    """De Vingerwacht: the melody goes round five Fingers, one bar each (oboe, clarinet, flute, trumpet, cello)."""
    vijf = [("hobo", 0), ("klarinet", 0), ("fluit", 12), ("trompet", 0), ("cello", -12)]
    for i, (instr, _t) in enumerate(vijf):
        st.spoor("vinger_" + instr, instr, 0.85, 0.35)
    for naam in [n for n in st.sporen if n.startswith("melodie_")]:
        noten = st.sporen[naam][3]
        for s, d, k, v in noten:
            instr, tr = vijf[int(s // st.maat) % 5]
            st.noot("vinger_" + instr, s, d, k + tr, v)
        del st.sporen[naam]   # (a MIDI file has 15 melodic channels)
    return st


def typemachine(st):
    """De Stempelkolos: the typewriter (little wood clicks on the eighths) and its bell at the end of every line (every two bars)."""
    st.spoor("tik", "slagwerk", 0.45, 0.2)
    st.spoor("ting", "glocken", 0.45, 0.4)
    r = random.Random(11403)
    eind = max(e for _a, e, _p, _r in st.akkoorden)
    t = 0.0
    while t < eind - 1e-6:
        if (t % 8) < 7:
            st.noot("tik", t, 0.1, r.choice((TIK, TAK, CLAVES)), r.randint(30, 54))
        else:
            st.noot("tik", t, 0.3, TRIANGEL, 70)
            st.noot("ting", t, 1.0, 96, 72)
        t += 0.5
    return st


def kaastoeter(st):
    """Mascarpone: Brie's cheese horn far away: every four bars a long low trumpet note, a little out of tune, very soft."""
    st.spoor("kaastoeter", "trompet", 0.35, 0.75)
    eind = max(e for _a, e, _p, _r in st.akkoorden)
    t = 2.0 * st.maat
    while t < eind - 1e-6:
        st.noot("kaastoeter", t, st.maat * 1.5, st.grond + 55 + (1 if int(t) % 3 == 0 else 0), 40)
        t += 4 * st.maat
    return st


def spinnen(st, sterk=1.0):
    """The Keizer's purr: a grinding bass under everything (two low notes a semitone apart, re-struck every two beats)."""
    eind = max(e for _a, e, _p, _r in st.akkoorden)
    st.spoor("spin", "contrabas", 0.55 * sterk, 0.4)
    st.spoor("spin2", "tremolo", 0.35 * sterk, 0.4)
    t = 0.0
    while t < eind - 1e-6:
        st.noot("spin", t, 1.9, st.grond + 24, 46)
        st.noot("spin2", t, 1.9, st.grond + 25, 30)
        t += 2
    return st


def smelt(st):
    """Camembert melts: every melody note longer, and a sinking grace note at its end (a semitone, then a whole tone, lower)."""
    for naam, sp in st.sporen.items():
        if not naam.startswith(("melodie_", "dubbel_")):
            continue
        uit = []
        for s, d, k, v in sp[3]:
            uit.append((s, d * 0.8, k, v))
            if d >= 0.9:
                uit.append((s + d * 0.8, d * 0.2, k - 1, int(v * 0.7)))
        sp[3][:] = uit
    return st


def wegvallen(st):
    """De Lege Maag: the instruments drop out one by one across the loop until only the bass and one melody are left."""
    namen = [n for n in st.sporen if not n.startswith(("bas_", "melodie_hoorn"))]
    eind = max(e for _a, e, _p, _r in st.akkoorden)
    for i, n in enumerate(sorted(namen)):
        t = eind * (i + 1) / (len(namen) + 1.5)
        st.sporen[n][3][:] = [x for x in st.sporen[n][3] if x[0] < t]
    return st


def keizer_in(st):
    """The Keizer's motif (twice, 8 bars) in sections A and A2 of a boss loop, on every track that carries the A melody there (its octave
    taken from the generated notes it replaces)."""
    B = st.maat
    for a in (2 * B, 18 * B):
        for naam, sp in list(st.sporen.items()):
            if not naam.startswith(("melodie_", "dubbel_", "fase_")):
                continue
            hier = [n for n in sp[3] if a <= n[0] < a + 8 * B]
            if not hier:
                continue
            midden = sum(n[2] for n in hier) / len(hier)
            vel = int(sum(n[3] for n in hier) / len(hier))
            weg(st, naam, a, a + 8 * B)
            rond = st.dichtstbij(int(midden) - 3, [st.grond])
            leg(st, naam, a, rond, vel, KEIZER)
            leg(st, naam, a + 4 * B, rond, vel + 4, KEIZER)
    return st


def _baas(s, fase=False):
    s = dict(s)
    s.setdefault("klasse", Stuk)
    n = s["naam"]
    st = baas(s, fase=fase)
    if n == "kudde":
        vals(st, 11401, 0.14)
    elif n == "stempelkolos":
        typemachine(st)
    elif n == "vingerwacht":
        vingers(st)
    elif n in ("camembert", "camembert_gesmolten"):
        vals(st, 11411, 0.06 if not fase else 0.12)
        if n == "camembert_gesmolten":
            smelt(st)
    elif n == "mascarpone":
        vals(st, 11412, 0.16 if not fase else 0.22)
        kaastoeter(st)
    elif n == "pecorino":
        vals(st, 11413, 0.2)
        spinnen(st)
    elif n == "keizer":
        keizer_in(st)
        spinnen(st, 1.2)
    elif n == "keizer_oog":
        keizer_in(st)
    elif n == "keizer_maag":
        keizer_in(st)
        spinnen(st, 0.8)
        wegvallen(st)
    return st


def _fanfare(s):
    s = dict(s)
    s.setdefault("klasse", Stuk)
    st = fanfare(s)
    if s["naam"] == "vingerwacht":   # the five Fingers play ONE chord together at the end
        for i, instr in enumerate(("hobo", "klarinet", "fluit", "trompet", "cello")):
            st.spoor("vijf_" + instr, instr, 0.8, 0.45)
            st.noot("vijf_" + instr, 4, 4, st.grond + (40, 52, 59, 64, 71)[i], 82)
    return st


def pootje():
    """Finale phase 4, Het Laatste Pootje: silence, and a music box that plays the kitchen cat's waltz (zone 10: the work song in 3/4,
    in major), slower and slower; a harp note now and then. A loop (the phase lasts as long as it lasts)."""
    st = Stuk("keizer_pootje", "F", "majeur", 72, 3, seed=11424, lus=True)
    st.zet_akkoorden(0, "1 4 1 5 1 4 5 1 4 5 1 1")
    st.spoor("doos", "speeldoos", 0.7, 0.6)
    st.spoor("harp", "harp", 0.4, 0.6)
    rond = st.grond + 72
    t = 0.0
    for i, (bar, beat, dur, g) in enumerate(SLAAP):
        rek = 1.0 + i * 0.05   # slower and slower
        st.noot("doos", t, dur * rek * 0.8, _key(st, g, rond), max(30, 60 - i))
        t += dur * rek
    for b in range(0, 36, 6):
        st.noot("harp", b, 5, st.grond + 41, 26)
    return st


# ------------------------------------------------------------------------------------------------------------- the finale
ZONES = [   # (which town of which zone joins, its instrument, its octave): the gave adds them one by one
    ("Zwamzoet", "speeldoos", 72), ("Kandijkom", "accordeon", 60), ("Honingtak", "marimba", 67), ("Hoogvads", "strijkers", 60),
    ("Saffraanpoort", "kanun", 67), ("Vadswatt", "koper", 55), ("Het Ridderrijk", "hoorn", 55), ("Het Boek", "harp", 64), ("Onderdak", "blokfluit", 72)]


def gave():
    """The gave (VERHAAL11 hq17): the music box finds the note of the guh theme; then the towns of every zone join, layer by layer, until
    the whole theme sounds (C major, 4/4, 84 bpm; the leitmotif ten times, ~2 min, not a loop)."""
    st = Stuk("zone11_gave", "C", "majeur", 84, 4, seed=11501)
    n = len(ZONES) + 1
    for i in range(n):
        st.zet_akkoorden(i * 16, st.LEIDMOTIEF_AKKOORDEN + " " + st.LEIDMOTIEF_AKKOORDEN)
    st.zet_akkoorden(n * 16, "1 1")
    st.spoor("doos", "speeldoos", 0.75, 0.55)
    st.spoor("bas", "contrabas", 0.5, 0.45)
    st.spoor("pad", "warmpad", 0.35, 0.55)
    st.spoor("koor", "koor", 0.5, 0.6)
    # first: the music box searches (a few wrong notes, then the first note held), then plays the theme alone
    for i, k in enumerate((64, 62, 65, 60)):
        st.noot("doos", i * 0.75, 0.6, k, 44)
    st.leidmotief("doos", 4, 56, 72)
    for i, (_z, instr, okt) in enumerate(ZONES):
        a = (i + 1) * 16
        st.spoor("z_" + instr, instr, 0.6, 0.45)
        for j, (_zz, ins2, ok2) in enumerate(ZONES[: i + 1]):
            if j == i:
                st.leidmotief("z_" + ins2, a, 58, ok2)
            elif j % 3 == i % 3:
                st.pad("z_" + ins2, a, a + 16, ok2, 30)
        st.leidmotief("doos", a + 8, 50, 72)
        st.bas("bas", a, a + 16, 36, 30 + 2 * i, stijl="kwart")
        if i >= 4:
            st.pad("pad", a, a + 16, 60, 22 + i)
    st.leidmotief("koor", (n - 1) * 16 + 8, 60, 60)
    st.noot("doos", n * 16, 7, 72, 50)
    for k in (48, 55, 60, 64, 67):
        st.noot("pad", n * 16, 7, k, 34)
    return st


def bloeiwegen():
    """bloeiwegen: the theme with everything on it, bright and moving (D major, 4/4, 104 bpm, ~60 s)."""
    s = dict(naam="zone11_bloeiwegen", toon="D", modus="majeur", bpm=104, maat=4, seed=11502, leidmotief="A",
             A="", B="4 1 6m 5 | 4 1 5 1",
             melodie=("trompet", 62, 79, 70), melodie2=("viool", 67, 86, 66), melodieB=("accordeon", 62, 79, 64),
             begeleiding=[("bas", "tuba", 38, "kwint", 54, _g(gain=0.6)), ("wals", "gitaar", 55, 30, _g(gain=0.42)),
                          ("slag", "slagwerk", [(0, KICK, 46), (1, SNARE, 30), (2, KICK, 42), (3, SNARE, 34), (3.5, HAT, 22)], _g(gain=0.35, galm=0.25)),
                          ("arp", "harp", 62, 0.5, "golf", 30, _g(gain=0.35))],
             vol=[("pad", "strijkers", 60, 34, _g(gain=0.4)), ("arp", "glocken", 79, 1.0, "neer", 26, _g(gain=0.25)),
                  ("pad", "koor", 57, 30, _g(gain=0.35))],
             intro=[("arp", "harp", 62, 0.5, "golf", 28, _g(gain=0.35))], echo=("fluitje", 1.0, 0.25, 12))
    return gebied(s)


def aftiteling():
    """The credits: the theme, then a medley (Mo's song, the miners' work song, Stilleveen's song, the Keizer's motif turned major: he
    is a kitten now), then the theme once more with everybody (G major, ~2.5 min, not a loop)."""
    st = Stuk("zone11_aftiteling", "G", "majeur", 96, 4, seed=11503)
    lm = st.LEIDMOTIEF_AKKOORDEN + " " + st.LEIDMOTIEF_AKKOORDEN
    delen = [("thema", lm), ("mo", MO_AKK), ("werk", "1 57 6m,4 5,1 1 57 6m,4 5,1"), ("stil", "1 4 2m 5 1 6m 4,5 1 1 1 1"),
             ("kater", "1 5 6m 1 1 5 6m 1"), ("slot", lm), ("einde", "1 1")]
    S, t = {}, 0.0
    for naam, rij in delen:
        rij = rij.replace("|", " ")
        st.zet_akkoorden(t, rij)
        S[naam] = (t, t + len(rij.split()) * 4)
        t = S[naam][1]
    for naam, instr, g, w in (("mel", "fluit", 0.7, 0.45), ("mel2", "viool", 0.6, 0.45), ("acc", "accordeon", 0.5, 0.4), ("bas", "contrabas", 0.55, 0.4),
                              ("pad", "strijkers", 0.4, 0.55), ("harp", "harp", 0.4, 0.55), ("koor", "koor", 0.45, 0.6), ("doos", "speeldoos", 0.6, 0.55),
                              ("slag", "slagwerk", 0.3, 0.25), ("hoorn", "hoorn", 0.55, 0.45)):
        st.spoor(naam, instr, g, w)
    st.leidmotief("mel", S["thema"][0], 64, 67)
    st.leidmotief("mel", S["thema"][0] + 16, 66, 67)
    st.arpeggio("harp", *S["thema"], 60, 30, stap=0.5, vorm="golf")
    mo(st, "acc", S["mo"][0], 67, 62)
    st.walsbegeleiding("harp", *S["mo"], 60, 26)
    werk(st, "hoorn", S["werk"][0], 55, 62)
    werk(st, "koor", S["werk"][0] + 16, 55, 58)
    leg(st, "mel2", S["stil"][0], 67, 62, STIL, rek=4 / 3, maat=3)
    leg(st, "doos", S["kater"][0], 79, 56, [(b, bt, d, g if g >= 0 else g + 7) for b, bt, d, g in KEIZER])
    leg(st, "doos", S["kater"][0] + 16, 79, 52, [(b, bt, d, g if g >= 0 else g + 7) for b, bt, d, g in KEIZER])
    st.leidmotief("mel", S["slot"][0], 70, 67)
    st.leidmotief("mel2", S["slot"][0], 62, 79)
    st.leidmotief("koor", S["slot"][0] + 16, 64, 67)
    for naam in ("thema", "mo", "werk", "stil", "kater", "slot"):
        st.bas("bas", *S[naam], 43, 40, stijl="kwart")
        st.pad("pad", *S[naam], 60, 26 if naam != "slot" else 34)
    st.slag("slag", *S["mo"], [(0, KICK, 40), (1, SNARE, 26), (2, KICK, 36), (3, SNARE, 28)])
    st.slag("slag", *S["slot"], [(0, KICK, 44), (1, SNARE, 28), (2, KICK, 40), (3, SNARE, 30)])
    a = S["einde"][0]
    for k in (55, 62, 67, 71, 74):
        st.noot("pad", a, 7, k, 36)
    st.noot("mel", a, 7, 79, 52)
    return st


def na():
    """After the credits: only a campfire and a fluitje (the theme once, slowly; a guitar chord under it). The crackle is the scene's own."""
    st = Stuk("zone11_na", "G", "majeur", 66, 4, seed=11504)
    st.zet_akkoorden(0, st.LEIDMOTIEF_AKKOORDEN + " 1")
    st.spoor("fluit", "fluitje", 0.65, 0.55)
    st.spoor("git", "gitaar", 0.35, 0.5)
    st.leidmotief("fluit", 0, 50, 79)
    for a in st.akkoorden:
        st.arpeggio("git", a[0], a[1], 55, 22, stap=1.0, vorm="op")
    st.noot("fluit", 16, 3.5, 79, 40)
    return st


def radio():
    """The Radio Guh jingle (08:00, r3_8): xylophone up, a trumpet ta-da, a little bell. ~6 s."""
    st = Stuk("zone11_radio", "C", "majeur", 132, 4, seed=11505)
    st.zet_akkoorden(0, "1 5 1")
    st.spoor("xyl", "xylofoon", 0.7, 0.35)
    st.spoor("tr", "trompet", 0.7, 0.4)
    st.spoor("bel", "glocken", 0.5, 0.5)
    st.spoor("slag", "slagwerk", 0.4, 0.3)
    for i, k in enumerate((72, 76, 79, 84)):
        st.noot("xyl", i * 0.5, 0.45, k, 70)
    for s, d, k in ((2, 0.33, 79), (2.33, 0.33, 79), (2.67, 0.33, 79), (3, 2.5, 84)):
        st.noot("tr", 4 + s - 2, d, k - 12, 76)
    st.noot("bel", 7, 3, 96, 60)
    st.slag("slag", 4, 8, [(0, KICK, 60), (1, SNARE, 40)])
    return st


# ------------------------------------------------------------------------------------------------------------- the discs
def schijf_stilleveen():
    """The disc "Stilleveen zingt" (r1_8): the song back. A fiddle alone, the village sings it, the fluitje and the accordion answer, all
    together, and the fiddle says goodnight (A major, 3/4, ~80 s)."""
    st = Stuk("stilleveen_zingt", "A", "majeur", 104, 3, seed=11601)
    delen = [("intro", "1 1"), ("v1", STIL_AKK), ("v2", STIL_AKK), ("brug", "4 1 2m 5 | 4 1 5 1"), ("v3", STIL_AKK), ("v4", STIL_AKK), ("slot", "1 1 1")]
    S, t = {}, 0.0
    for naam, rij in delen:
        rij = rij.replace("|", " ")
        st.zet_akkoorden(t, rij)
        S[naam] = (t, t + len(rij.split()) * 3)
        t = S[naam][1]
    for naam, instr, g, w in (("viool", "viool", 0.75, 0.45), ("koor", "oohs", 0.6, 0.55), ("fluit", "fluitje", 0.6, 0.45), ("acc", "accordeon", 0.5, 0.4),
                              ("bas", "contrabas", 0.5, 0.4), ("harp", "harp", 0.4, 0.55)):
        st.spoor(naam, instr, g, w)
    rond = 69
    st.arpeggio("harp", *S["intro"], 64, 30, stap=1.0, vorm="op")
    stil(st, "viool", S["v1"][0], rond, 60)
    st.bas("bas", *S["v1"], 45, 34, stijl="wals")
    stil(st, "koor", S["v2"][0], rond - 12, 60)
    st.walsbegeleiding("acc", *S["v2"], 57, 28)
    st.bas("bas", *S["v2"], 45, 38, stijl="wals")
    st.periode("fluit", S["brug"][0], 56, 74, 91, rustig=True)
    st.walsbegeleiding("acc", *S["brug"], 57, 28)
    st.bas("bas", *S["brug"], 45, 38, stijl="wals")
    stil(st, "fluit", S["v3"][0], rond + 12, 54)
    stil(st, "acc", S["v3"][0], rond, 50)
    st.bas("bas", *S["v3"], 45, 38, stijl="wals")
    for sp, k, v in (("viool", rond, 62), ("koor", rond - 12, 60), ("fluit", rond + 12, 50)):
        stil(st, sp, S["v4"][0], k, v)
    st.walsbegeleiding("acc", *S["v4"], 57, 30)
    st.bas("bas", *S["v4"], 45, 40, stijl="wals")
    st.arpeggio("harp", *S["v4"], 64, 26, stap=1.0, vorm="op")
    a = S["slot"][0]
    for i, (bar, beat, dur, g) in enumerate(STIL[:3]):
        st.noot("viool", a + i * 1.5, 1.4, _key(st, g, rond), 50 - 4 * i)
    st.noot("viool", a + 5, 4, rond, 44)
    return st


def schijf_grauwhoven():
    """The disc "Goedemorgen Grauwhoven" (r3_8): a morning broadcast. The jingle, Mo's song on the toeters (the first request), a
    waltz for the bakery (a recipe), and a lullaby for whoever stood in line all night (Bb major, 4/4, ~85 s)."""
    st = Stuk("goedemorgen_grauwhoven", "Bb", "majeur", 100, 4, seed=11602)
    delen = [("jingle", "1 5"), ("mo", MO_AKK), ("mo2", MO_AKK), ("recept", "4 1 2m 5 | 4 1 5 1"), ("slaap", "1 6m 4 5 | 1 4 5 1"), ("uit", "1 1")]
    S, t = {}, 0.0
    for naam, rij in delen:
        rij = rij.replace("|", " ")
        st.zet_akkoorden(t, rij)
        S[naam] = (t, t + len(rij.split()) * 4)
        t = S[naam][1]
    for naam, instr, g, w in (("xyl", "xylofoon", 0.6, 0.35), ("tr", "trompet", 0.7, 0.45), ("koper", "koper", 0.4, 0.45), ("tuba", "tuba", 0.55, 0.4),
                              ("acc", "accordeon", 0.55, 0.45), ("doos", "speeldoos", 0.6, 0.6), ("str", "strijkers", 0.4, 0.55),
                              ("slag", "slagwerk", 0.35, 0.25)):
        st.spoor(naam, instr, g, w)
    for i, k in enumerate((70, 74, 77, 82)):
        st.noot("xyl", i * 0.5, 0.45, k, 66)
    st.noot("tr", 4, 3, 70, 66)
    mo(st, "tr", S["mo"][0], 70, 64)
    st.bas("tuba", *S["mo"], 34, 50, stijl="kwint")
    st.pad("koper", *S["mo"], 58, 30)
    st.slag("slag", *S["mo"], [(0, KICK, 44), (1, SNARE, 30), (2, KICK, 40), (3, SNARE, 32)])
    mo(st, "acc", S["mo2"][0], 70, 60)
    mo(st, "tr", S["mo2"][0], 82, 50)
    st.bas("tuba", *S["mo2"], 34, 50, stijl="kwint")
    st.slag("slag", *S["mo2"], [(0, KICK, 46), (1, SNARE, 32), (2, KICK, 42), (3, SNARE, 34), (3.5, HAT, 22)])
    st.periode("acc", S["recept"][0], 58, 65, 82)
    st.walsbegeleiding("str", *S["recept"], 58, 26)
    st.bas("tuba", *S["recept"], 34, 44, stijl="kwart")
    st.periode("doos", S["slaap"][0], 52, 74, 91, rustig=True)
    st.pad("str", *S["slaap"], 58, 24)
    a = S["uit"][0]
    for i, k in enumerate((82, 77, 74, 70)):
        st.noot("xyl", a + i * 0.5, 0.45, k, 50)
    st.noot("doos", a + 2.5, 4, 70, 40)
    return st


# ------------------------------------------------------------------------------------------------------------- the list
GEBIED_NAMEN = [s["naam"] for s in GEBIEDEN]
STAD_NAMEN = [s["naam"] for s in STEDEN] + [STILLEVEEN["naam"]] + [s["naam"] for s in WACHTRIJ]
BAAS_NAMEN = [s["naam"] for s in BAZEN]
LOSSE_BAZEN = ["camembert_gesmolten", "keizer_oog", "keizer_maag", "keizer_pootje"]
FINALE = {"zone11_gave": gave, "zone11_bloeiwegen": bloeiwegen, "zone11_aftiteling": aftiteling, "zone11_na": na}
SCHIJVEN = {"stilleveen_zingt": schijf_stilleveen, "goedemorgen_grauwhoven": schijf_grauwhoven}


def alle():
    """[(group, name, make(), render options)] for maak_muziek (via stukken.alle())."""
    l = []
    rustig = {"galm": 3.2, "rms": -25.0, "uitval": 2.0, "kwaliteit": 0.5}
    for s in GEBIEDEN:
        l.append(("gebied", s["naam"], (lambda s=s: _gebied(s, EXTRA_GEBIED.get(s["naam"]))), dict(rustig)))
    stad = {"galm": 2.6, "rms": -25.0, "uitval": 2.0, "kwaliteit": 0.5}
    for s in STEDEN:
        l.append(("stad", s["naam"], (lambda s=s: _gebied(s)), dict(stad)))
    l.append(("stad", STILLEVEEN["naam"], lambda: _gebied(STILLEVEEN, stil_in("A", "A2", "A3")), dict(stad)))
    for s in WACHTRIJ:
        l.append(("stad", s["naam"], (lambda s=s: _gebied(s, mo_in("A", "A2", "A3"))), dict(stad)))
    lus = {"lus": True, "galm": 1.8, "rms": -21.0, "helder": 6500, "kwaliteit": 0.55}
    for s in BAZEN:
        l.append(("baas", s["naam"], (lambda s=s: _baas(s)), dict(lus)))
        zacht = s["naam"] in ("keizer",)
        l.append(("baas", s["naam"] + "_fase", (lambda s=s: _baas(s, fase=True)),
                  dict(lus, rms=-21.0 if zacht else -20.0, helder=7000, galm=2.0)))
        l.append(("fanfare", s["naam"], (lambda s=s: _fanfare(s)), {"galm": 2.2, "rms": -21.0, "uitval": 0.6, "kwaliteit": 0.5}))
    l.append(("baas", "camembert_gesmolten", lambda: _baas(GESMOLTEN), dict(lus, rms=-23.0, galm=2.6)))
    l.append(("baas", "keizer_oog", lambda: _baas(OOG), dict(lus, rms=-22.0, galm=2.8, helder=8000)))
    l.append(("baas", "keizer_maag", lambda: _baas(MAAG), dict(lus, rms=-23.0, galm=2.6)))
    l.append(("baas", "keizer_pootje", pootje, dict(lus, rms=-25.0, galm=3.0)))
    film = {"galm": 2.6, "rms": -22.0, "uitval": 2.5, "kwaliteit": 0.5}
    for naam, maak in FINALE.items():
        l.append(("finale", naam, maak, dict(film)))
    for naam, maak in SCHIJVEN.items():
        l.append(("schijf", naam, maak, {"galm": 2.6, "rms": -23.0, "uitval": 2.5, "kwaliteit": 0.5}))
    l.append(("zone11", "radio", radio, {"galm": 1.6, "rms": -20.0, "uitval": 0.8, "kwaliteit": 0.5}))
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
        print(f"{len(werk_)} pieces composed")
        return
    from concurrent.futures import ProcessPoolExecutor
    with ProcessPoolExecutor(max_workers=int(os.environ.get("GUHS_GELUID_PROC", "6"))) as ex:
        for regel in ex.map(M.render_een, werk_):
            print(regel, flush=True)


if __name__ == "__main__":
    import sys
    main(sys.argv[1:])
