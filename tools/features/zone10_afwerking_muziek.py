"""
z10-afwerking, helper of vadsrijk_zone10_afwerking.py (not a feature itself): the music of the five films of zone 10 (Java:
zone10/afwerking/Z10Films + client/Z10FilmMuziek). The music: tools/vadsrijk/geluid/holleberg_films.py
(sounds/vadsrijk/muziek/film/zone10_<id>.ogg); here only the sounds.json entries (add-only) and a check that the files exist.
"""
import os

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HIER))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")

FILMS = ("koningslaan", "keukenkatje", "hartslag", "poort_open", "troonzaal10")


def sound_id(film):
    return f"vr.zone10afwerking.film.{film}"


def pad(film):
    return f"film/zone10_{film}"


def controleer():
    mis = [f for f in FILMS if not os.path.exists(os.path.join(A, "sounds", "vadsrijk", "muziek", pad(f) + ".ogg"))]
    if mis:
        raise SystemExit(f"zone10_afwerking_muziek: film music missing (render tools/vadsrijk/geluid/holleberg_films.py): {mis}")


def sounds(d):
    for f in FILMS:
        d[sound_id(f)] = {"sounds": [{"name": f"guhs:vadsrijk/muziek/{pad(f)}", "stream": True}]}


def build(h):
    controleer()
    h.patch_json(os.path.join(A, "sounds.json"), sounds)
