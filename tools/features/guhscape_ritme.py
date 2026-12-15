"""
1.14 Guhscape, golf 3, agent ritme: the ritme arena. Java: feature/guhscape/ritme (RitmeArena, RitmeKegel, RitmeMika, ...).

  build(h)    the ritme-Mika's animations (geckolib/animations/entity/gs_ritme_mika.animation.json: idle + a slam to the left,
              the middle and the right, for the normal Mika model drawn 3x as large) and the texts (nl_nl and en_us both Dutch).

Standalone (from the project root): python tools/features/guhscape_ritme.py
"""
import json
import os

A = os.path.join("src", "main", "resources", "assets", "guhs")

TEKSTEN = {
    "entity.guhs.gs_ritme_mika": "Ritme-Mika",
    "gui.guhs.guhscape.ritme.niveau.makkelijk": "Makkelijk",
    "gui.guhs.guhscape.ritme.niveau.medium": "Medium",
    "gui.guhs.guhscape.ritme.niveau.moeilijk": "Moeilijk",
    "gui.guhs.guhscape.ritme.welkom": "Welkom in de ritme-arena (%s). Ontwijk de rode kegels en mep terug tussen de klappen door. Je hebt %s.",
    "gui.guhs.guhscape.ritme.aftel": "%s...",
    "gui.guhs.guhscape.ritme.vecht": "Tik, tak... KLAP! Daar gaat-ie, vads!",
    "gui.guhs.guhscape.ritme.plat": "Plats! De Ritme-Mika tikt je de vlakte op. Geen zorgen, het is oefenen: nog een keer vanaf het begin.",
    "gui.guhs.guhscape.ritme.gewonnen": "De Ritme-Mika valt uit de maat! Tijd: %s (%s).",
    "gui.guhs.guhscape.ritme.record": "Nieuw ritme-record (%s): %s door %s! Njeg!",
    "gui.guhs.guhscape.ritme.te_laat": "De tijd is op. De Ritme-Mika gaapt en wint op punten.",
    "gui.guhs.guhscape.ritme.uit": "Je stapt uit de maat en laat de ritme-arena achter je.",
    "gui.guhs.guhscape.ritme.bezet": "Alle ritme-arena's zijn bezet. Even wachten op de volgende maat.",
    "gui.guhs.guhscape.ritme.niet_jouw": "Dit is niet jouw gevecht. Hij danst al met iemand anders.",
    "gui.guhs.guhscape.ritme.onderzoek": "Een hele grote Mika met een heel goed ritmegevoel. Tik, tak, KLAP.",
    "gui.guhs.guhscape.ritme.bord.titel": "Ritme-Mika: snelste tijden",
    "gui.guhs.guhscape.ritme.bord.regel": "%s: %s (%s)",
    "gui.guhs.guhscape.ritme.bord.leeg": "%s: nog niemand",
    "gui.guhs.guhscape.ritme.hud.kop": "Ritme-Mika (%s)",
    "gui.guhs.guhscape.ritme.hud.tijd": "Tijd %s / %s",
}


def _kf(**kw):
    return kw


def _idle():
    """The guh idle (breathing, ear flicks, tail) a little slower: a big cat is a calm cat, until the beat."""
    return {
        "loop": True,
        "animation_length": 4.0,
        "bones": {
            "body": {"scale": {"0.0": [1, 1, 1], "2.0": [1.03, 1.05, 1.0], "4.0": [1, 1, 1]}},
            "head": {"rotation": {"0.0": [0, 0, 0], "2.0": [-2, 0, 0], "4.0": [0, 0, 0]}},
            "ear_left": {"rotation": {"0.0": [0, 0, 0], "2.6": [0, 0, 0], "2.75": [0, 0, -14], "2.9": [0, 0, 0], "4.0": [0, 0, 0]}},
            "ear_right": {"rotation": {"0.0": [0, 0, 0], "3.1": [0, 0, 0], "3.25": [0, 0, 14], "3.4": [0, 0, 0], "4.0": [0, 0, 0]}},
            "tail": {"rotation": {"0.0": [0, -12, 0], "1.0": [0, 12, 0], "2.0": [0, -12, 0], "3.0": [0, 12, 0], "4.0": [0, -12, 0]}},
        },
    }


# the slam: wind up (0 - 0.30 s: rear up, paw(s) high, ears back), down on the beat (0.45 s: squash), back (0.80 s).
# It is started one game tick (0.6 s) before the slam lands, so the squash comes just before the hit.
OP, NEER, TERUG = "0.3", "0.45", "0.8"


def _slag(kant):
    poot = {"links": ["leg_front_left"], "rechts": ["leg_front_right"], "midden": ["leg_front_left", "leg_front_right"]}[kant]
    draai = {"links": 28, "rechts": -28, "midden": 0}[kant]
    bones = {
        "root": {
            "position": {"0.0": [0, 0, 0], OP: [0, 2.5, 1.5], NEER: [0, -0.5, -1.5], TERUG: [0, 0, 0]},
            "rotation": {"0.0": [0, 0, 0], OP: [-14, draai * 0.6, 0], NEER: [8, draai, 0], TERUG: [0, 0, 0]},
        },
        "body": {"scale": {"0.0": [1, 1, 1], OP: [0.96, 1.08, 1.0], NEER: [1.1, 0.88, 1.06], "0.6": [1, 1, 1]}},
        "head": {"rotation": {"0.0": [0, 0, 0], OP: [-12, 0, 0], NEER: [14, 0, 0], TERUG: [0, 0, 0]}},
        "ear_left": {"rotation": {"0.0": [0, 0, 0], OP: [28, 0, -18], NEER: [-6, 0, 6], TERUG: [0, 0, 0]}},
        "ear_right": {"rotation": {"0.0": [0, 0, 0], OP: [28, 0, 18], NEER: [-6, 0, -6], TERUG: [0, 0, 0]}},
        "tail": {"rotation": {"0.0": [0, 0, 0], OP: [-25, 0, 0], NEER: [10, 0, 0], TERUG: [0, 0, 0]}},
    }
    for p in poot:
        bones[p] = {
            "rotation": {"0.0": [0, 0, 0], OP: [-95, 0, 0], NEER: [12, 0, 0], TERUG: [0, 0, 0]},
            "position": {"0.0": [0, 0, 0], OP: [0, 4, -1], NEER: [0, 0, -1.5], TERUG: [0, 0, 0]},
        }
    return {"loop": False, "animation_length": float(TERUG), "bones": bones}


def animaties():
    return {
        "format_version": "1.8.0",
        "animations": {
            "animation.gs_ritme_mika.idle": _idle(),
            "animation.gs_ritme_mika.slag_links": _slag("links"),
            "animation.gs_ritme_mika.slag_midden": _slag("midden"),
            "animation.gs_ritme_mika.slag_rechts": _slag("rechts"),
        },
    }


def _w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def build(h=None):
    _w(os.path.join(A, "geckolib", "animations", "entity", "gs_ritme_mika.animation.json"), animaties())
    if h is not None:
        for k, nl in TEKSTEN.items():
            h.lang(k, nl, nl)


def _direct():
    build()
    _w(os.path.join("tools", "lang", "en", "guhscape_ritme.json"), dict(TEKSTEN))
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(TEKSTEN)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_ritme: animations (idle + 3 slams), {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
