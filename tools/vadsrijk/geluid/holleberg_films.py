"""
z10-afwerking: the music of the five films of zone 10, De Holle Berg (the scenes of zone10/verhaal that had none: NOTITIES_Z10_LEVEN "Niet
gedaan"). All five are built on the zone's leitmotif, HET WERKLIED of the miners ("Een, twee, HAK! | Een, twee, SOEP!", holleberg.WERK), or
on its slow twin, the lullaby "Slaap maar, berg" (holleberg.SLAAP). Nothing of holleberg.py is changed; its motifs and helpers are imported.

  koningslaan   Het Vergeten Rijk, the avenue of the old kings (a text panel: no fixed length; ~48 s, not a loop): cold strings and a
                wordless choir that hums fragments of the lullaby, then wonder: celesta and the choir sing its first half, ending in major.
  keukenkatje   the sepia memory of the kitchen cat (~26 s): a music-box waltz of the work song, a harp, a soft pizzicato bass.
  hartslag      the Bergeshart wakes (camera, ~35 s): its hum on an A, a heartbeat that starts slow, the lullaby swelling on a flute and
                strings over a warm pad, ending on A major.
  poort_open    the great doors open (camera, ~15 s): a timpani swell, then the work song as a fanfare on trumpets and horns.
  troonzaal10   the view east from De Poorttoren to the grey Keizerrijk and the Oog (camera, ~23 s): low, ominous, the work song in minor on
                bassoon and horn over a held C, a bell that does not stop looking, an unresolved end.

Pieces -> src/main/resources/assets/guhs/sounds/vadsrijk/muziek/film/zone10_<id>.ogg; sounds.json ids vr.zone10afwerking.film.<id>
(tools/features/zone10_afwerking_muziek.py). Render (the SoundFont: GUHS_SF2, see maak_muziek.py), from the project root:
    python tools/vadsrijk/geluid/holleberg_films.py [part of a name] [--alleen-midi]
"""
from componist import Stuk
from holleberg import SLAAP, SLAAP_AKK, WERK, BEKKEN, KICK, TOM_L, TRIANGEL, _key, drone, slaap, werk

FILMS = ("koningslaan", "keukenkatje", "hartslag", "poort_open", "troonzaal10")


def _secties(st, *delen):
    """Puts the chords of the sections one after another; returns {name: (start, end)} in quarter units."""
    t, uit = 0.0, {}
    for naam, rij in delen:
        rij = rij.replace("|", " ")
        st.zet_akkoorden(t, rij)
        n = sum(1 for _ in rij.split())
        uit[naam] = (t, t + n * st.maat)
        t += n * st.maat
    return uit


def koningslaan():
    """Cold, solemn, then wonder (C minor, 3/4, 56 bpm, 15 bars)."""
    st = Stuk("film_zone10_koningslaan", "C", "mineur", 56, 3, seed=10601)
    S = _secties(st, ("intro", "1 1"), ("koud", "1 6 4 5m"), ("groei", "6 7 1 1"), ("wonder", "1 7 6 5M"), ("slot", "1M"))
    rond = st.grond + 48
    st.spoor("str", "strijkers", 0.45, 0.6)
    st.spoor("bas", "contrabas", 0.45, 0.5)
    st.spoor("oohs", "oohs", 0.6, 0.65)
    st.spoor("cel", "cello", 0.5, 0.55)
    st.spoor("glo", "celesta", 0.3, 0.75)
    st.spoor("koor", "koor", 0.55, 0.65)
    st.spoor("bel", "buisklok", 0.35, 0.7)
    # intro: an empty avenue: a low string chord, one far bell
    st.pad("str", *S["intro"], 48, 22)
    st.bas("bas", *S["intro"], 36, 28)
    st.noot("bel", 0, 4, 48, 34)
    # cold: the choir hums the first two bars of the lullaby and forgets how it goes; the cello tries again
    st.pad("str", *S["koud"], 50, 24)
    st.bas("bas", *S["koud"], 36, 30)
    slaap(st, "oohs", S["koud"][0], rond, 40, van=0, tot=2)
    slaap(st, "cel", S["koud"][0] + 6, rond - 12, 38, van=2, tot=4)
    # growing: strings climb, the celesta wakes up (a few glass notes)
    st.pad("str", *S["groei"], 55, 30, n=4)
    st.bas("bas", *S["groei"], 36, 34)
    st.arpeggio("glo", *S["groei"], 72, 20, stap=1.0, vorm="op")
    slaap(st, "cel", S["groei"][0], rond - 12, 44, van=4, tot=6)
    # wonder: the choir sings the first half of the lullaby, the celesta answers an octave up, the end turns to major
    a = S["wonder"][0]
    slaap(st, "koor", a, rond + 12, 52, van=0, tot=4)
    for bar, beat, dur, g in SLAAP[:9]:
        st.noot("glo", a + 3 + bar * 3 + beat, dur * 0.8, _key(st, g, rond + 24), 34)
    st.pad("str", *S["wonder"], 57, 36, n=4)
    st.bas("bas", *S["wonder"], 36, 38)
    e = S["slot"][0]
    for k in (48, 55, 60, 64, 67):   # C major, held
        st.noot("str", e, 6, k, 34)
    st.noot("koor", e, 6, 60, 40)
    st.noot("koor", e, 6, 64, 36)
    st.noot("glo", e + 1, 3, 84, 30)
    st.noot("bel", e, 5, 48, 30)
    return st


def keukenkatje():
    """A music-box waltz of the work song (F major, 3/4, 96 bpm, 14 bars): tender, a memory with a paw in it."""
    st = Stuk("film_zone10_keukenkatje", "F", "majeur", 96, 3, seed=10602)
    S = _secties(st, ("intro", "1 1"), ("wijs", "1 4 1 5 | 1 4 5 1"), ("slot", "4 5 1 1"))
    rond = st.grond + 60
    st.spoor("doos", "speeldoos", 0.7, 0.55)
    st.spoor("harp", "harp", 0.5, 0.55)
    st.spoor("bas", "pizz", 0.5, 0.45)
    st.spoor("glo", "celesta", 0.35, 0.65)
    st.arpeggio("harp", *S["intro"], 60, 30, stap=0.5, vorm="golf")
    # the work song as a waltz (the lullaby's 3/4 form, in major: the kitchen was warm)
    slaap(st, "doos", S["wijs"][0], rond + 12, 60, van=0, tot=8, legato=0.8)
    st.bas("bas", *S["wijs"], 41, 40, stijl="wals")
    st.walsbegeleiding("harp", *S["wijs"], 60, 26)
    # the cat steals a cheese nibble: two quick high notes, then the first bar once more, slower, on the celesta
    a = S["slot"][0]
    st.noot("doos", a, 0.3, rond + 24, 50)
    st.noot("doos", a + 0.35, 0.3, rond + 28, 46)
    for i, (bar, beat, dur, g) in enumerate(SLAAP[:3]):
        st.noot("glo", a + 1.5 + i * 1.5, 1.3, _key(st, g, rond + 12), 44 - i * 4)
    st.bas("bas", *S["slot"], 41, 34, stijl="heel")
    st.noot("doos", a + 7, 4, rond + 12, 40)
    st.noot("harp", a + 7, 4, rond - 12, 30)
    st.noot("harp", a + 7.5, 3.5, rond - 5, 26)
    return st


def hartslag():
    """The Bergeshart wakes (A minor -> A major, 3/4, 60 bpm, 10 bars + a held end): hum, heartbeat, the lullaby swelling."""
    st = Stuk("film_zone10_hartslag", "A", "mineur", 60, 3, seed=10603)
    S = _secties(st, ("zoem", "1 1"), ("wijs", SLAAP_AKK), ("slot", "1M"))
    rond = st.grond + 60
    # the hum on A all through (cold glass, then warm)
    st.spoor("zoem", "glaspad", 0.45, 0.6)
    for k in (45, 57):
        st.noot("zoem", 0, S["wijs"][0] + 0.5, k, 34)
    drone(st, "zoem_warm", "warmpad", [45, 57, 64], 36, gain=0.45)
    st.sporen["zoem_warm"][3][:] = [n for n in st.sporen["zoem_warm"][3] if n[0] >= S["wijs"][0] - 1e-6]
    st.spoor("diep", "contrabas", 0.4, 0.5)
    st.noot("diep", 0, S["slot"][1], 33, 30)
    # the heartbeat: lub-dub once a bar, first slow and soft (every second bar), then every bar
    st.spoor("hart", "slagwerk", 0.55, 0.35)
    t, n = 0.0, 0
    while t < S["slot"][0] - 1e-6:
        if t >= S["wijs"][0] or n % 2 == 0:
            v = 50 + min(30, int(t * 1.2))
            st.noot("hart", t, 0.3, KICK, v)
            st.noot("hart", t + 0.45, 0.3, TOM_L, v - 16)
        t += st.maat
        n += 1
    # the lullaby swells: flute first, the strings take it over in the second half
    st.spoor("fluit", "fluit", 0.6, 0.55)
    st.spoor("str", "strijkers", 0.5, 0.55)
    st.spoor("harp", "harp", 0.45, 0.55)
    st.spoor("glo", "glocken", 0.3, 0.65)
    a = S["wijs"][0]
    slaap(st, "fluit", a, rond, 50, van=0, tot=4)
    slaap(st, "fluit", a + 12, rond, 58, van=4, tot=8)
    slaap(st, "str", a + 12, rond - 12, 54, van=4, tot=8)
    st.pad("str", a, a + 12, 57, 30)
    st.arpeggio("harp", *S["wijs"], 57, 30, stap=1.0, vorm="op")
    # the end: pink, warm, the light to the ceiling: A major, the bells
    e = S["slot"][0]
    for k in (45, 52, 57, 61, 64, 69):
        st.noot("str", e, 6, k, 40)
    st.noot("fluit", e, 6, 73, 44)
    for i, k in enumerate((81, 85, 88, 93)):
        st.noot("glo", e + i * 0.5, 3, k, 40 - i * 3)
    st.noot("hart", e, 0.3, KICK, 70)
    st.noot("hart", e, 1.5, TRIANGEL, 40)
    return st


def poort_open():
    """The great doors open (D major, 4/4, 100 bpm, 6 bars): a timpani swell, the work song as a fanfare, a held chord."""
    st = Stuk("film_zone10_poort_open", "D", "majeur", 100, 4, seed=10604)
    S = _secties(st, ("aanloop", "5"), ("fanfare", "1 57 6m,4 5,1"), ("slot", "1"))
    rond = st.grond + 60
    st.spoor("pauk", "pauk", 0.6, 0.35)
    st.spoor("slag", "slagwerk", 0.5, 0.35)
    st.spoor("trompet", "trompet", 0.6, 0.4)
    st.spoor("hoorn", "hoorn", 0.55, 0.45)
    st.spoor("koper", "koper", 0.5, 0.4)
    st.spoor("bas", "tuba", 0.6, 0.35)
    st.spoor("str", "strijkers", 0.45, 0.45)
    # the swell: a timpani roll on A that grows, low brass under it (the doors start to move)
    t = 0.0
    while t < 4 - 1e-6:
        st.noot("pauk", t, 0.24, 45, 40 + int(t * 12))
        t += 0.25
    st.pad("koper", *S["aanloop"], 52, 40)
    st.bas("bas", *S["aanloop"], 33, 50)
    # Een, twee, HAK! on the trumpets, the horns an octave lower; a cymbal on every hit
    a = S["fanfare"][0]
    werk(st, "trompet", a, rond, 84)
    werk(st, "hoorn", a, rond - 12, 70)
    st.pad("koper", *S["fanfare"], 55, 50)
    st.pad("str", *S["fanfare"], 60, 40, n=4)
    st.bas("bas", *S["fanfare"], 38, 60, stijl="kwint")
    for bar in range(4):
        st.noot("slag", a + bar * 4 + 2, 0.6, BEKKEN, 60 + bar * 6)
        st.noot("pauk", a + bar * 4, 0.6, 38, 66)
        st.noot("pauk", a + bar * 4 + 2, 0.6, 45, 70)
    # the doors are open: D major held, a big cymbal
    e = S["slot"][0]
    for k in (50, 57, 62, 66, 69, 74):
        st.noot("str", e, 4, k, 52)
        st.noot("koper", e, 4, k, 56)
    st.noot("trompet", e, 4, 74, 80)
    st.noot("bas", e, 4, 38, 64)
    st.noot("slag", e, 2, BEKKEN, 82)
    st.noot("pauk", e, 0.8, 38, 84)
    return st


def troonzaal10():
    """Grey, low, watching (C harmonic minor, 4/4, 64 bpm, 6 bars): the work song in minor over a held C, a bell like an eye."""
    st = Stuk("film_zone10_troonzaal10", "C", "harm", 64, 4, seed=10605)
    S = _secties(st, ("vlakte", "1"), ("lied", "1 6 4 5M"), ("oog", "6d"))
    rond = st.grond + 48
    st.spoor("diep", "contrabas", 0.55, 0.5)
    st.spoor("tuba", "tuba", 0.45, 0.45)
    st.spoor("trem", "tremolo", 0.4, 0.5)
    st.spoor("fagot", "fagot", 0.6, 0.45)
    st.spoor("hoorn", "hoorn", 0.5, 0.5)
    st.spoor("bel", "buisklok", 0.4, 0.7)
    st.spoor("koor", "oohs", 0.4, 0.65)
    eind = S["oog"][1]
    # the plain: a held low C, string tremolo that never rests
    st.noot("diep", 0, eind + 2, 36, 46)
    st.noot("tuba", 0, eind + 2, 24 + 12, 34)
    st.pad("trem", 0, eind, 48, 26)
    # Een, twee, HAK! in minor, slow and heavy on the bassoon; the horn answers a bar late, an octave higher, softer
    a = S["lied"][0]
    werk(st, "fagot", a, rond - 12, 58)
    for bar, beat, dur, g in [w for w in WERK if w[0] < 3]:
        st.noot("hoorn", a + 4 + bar * 4 + beat, dur * 0.95, _key(st, g, rond), 40)
    st.pad("koor", *S["lied"], 55, 24)
    # the Oog: one grey bell per bar, always on the same note; at the end it does not resolve
    t = 0.0
    while t < eind - 1e-6:
        st.noot("bel", t, 3.5, 54, 36)   # F#: outside the key, it stares
        t += 4
    e = S["oog"][0]
    for k in (48, 51, 54, 57):
        st.noot("koor", e, 6, k, 30)
    st.noot("bel", e + 2, 4, 54, 44)
    return st


MAAK = {"koningslaan": koningslaan, "keukenkatje": keukenkatje, "hartslag": hartslag, "poort_open": poort_open, "troonzaal10": troonzaal10}


def alle():
    """[(group, name, make(), render options)] as holleberg.alle()."""
    opties = {"galm": 2.6, "rms": -23.0, "uitval": 2.0, "kwaliteit": 0.5}
    return [("film", "zone10_" + f, MAAK[f], dict(opties)) for f in FILMS]


def main(deel):
    import os

    import maak_muziek as M
    from componist import schrijf_midi
    werk_ = []
    woorden = [d for d in deel if not d.startswith("--")]
    for groep, naam, maak, opties in alle():
        if woorden and not any(d in naam for d in woorden):
            continue
        mid = os.path.join(M.MIDI, groep, naam + ".mid")
        os.makedirs(os.path.dirname(mid), exist_ok=True)
        st = maak()
        schrijf_midi(st, mid)
        print(f"{naam}: {st.lengte():.1f} beats = {st.lengte() * 60 / st.bpm:.1f} s", flush=True)
        werk_.append((groep, naam, mid, opties))
    if "--alleen-midi" in deel:
        return
    from concurrent.futures import ProcessPoolExecutor
    with ProcessPoolExecutor(max_workers=int(os.environ.get("GUHS_GELUID_PROC", "5"))) as ex:
        for regel in ex.map(M.render_een, werk_):
            print(regel, flush=True)


if __name__ == "__main__":
    import sys
    main(sys.argv[1:])
