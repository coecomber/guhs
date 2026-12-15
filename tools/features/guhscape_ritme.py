"""
1.14 Guhscape, golf 3, agent ritme: the ritme arena. Java: feature/guhscape/ritme (RitmeArena, RitmeKegel, RitmeMika, ...).

  build(h)    the ritme-Mika's model files (the user's own, copied from inspiration/guhscape models/ritme_mika) and the texts
              (nl_nl and en_us both Dutch).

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
    "gui.guhs.guhscape.ritme.hud.kop_woest": "Ritme-Mika (%s) - WOEDEND",
    "gui.guhs.guhscape.ritme.hud.sifons": "Sifons omgedraaid: %s / %s  (nog %s ticks)",
    "gui.guhs.guhscape.ritme.sifon": "Sifon",
    "gui.guhs.guhscape.ritme.actie.omdraaien": "Omdraaien",
    "gui.guhs.guhscape.ritme.sifon.begin": "De Ritme-Mika houdt de maat in en zuigt energie uit de vloer! Draai de %s sifons om, je hebt %s.",
    "gui.guhs.guhscape.ritme.sifon.gelukt": "De sifons slaan terug! De Ritme-Mika hapert even. Tik... tak... au.",
    "gui.guhs.guhscape.ritme.sifon.mislukt": "Te laat! De Ritme-Mika klapt in zijn pootjes en de schokgolf rolt over het zand.",
    "gui.guhs.guhscape.ritme.woede": "De Ritme-Mika raakt helemaal uit de maat! Rode bliksem, en de vloer brokkelt af. Vahoeg!",
}


# The ritme-Mika's model, texture, glowmask and animations are the user's own (made in Blockbench):
# MineScapeStory/inspiration/guhscape models/ritme_mika/ -> assets (gs_ritme_mika.*). build() copies them when that folder is there.
BRON = os.path.join("..", "inspiration", "guhscape models", "ritme_mika")
KOPIE = {
    "ritme_mika.geo.json": os.path.join(A, "geckolib", "models", "entity", "gs_ritme_mika.geo.json"),
    "ritme_mika.animation.json": os.path.join(A, "geckolib", "animations", "entity", "gs_ritme_mika.animation.json"),
    "ritme_mika.png": os.path.join(A, "textures", "entity", "gs_ritme_mika.png"),
    "ritme_mika_glowmask.png": os.path.join(A, "textures", "entity", "gs_ritme_mika_glowmask.png"),
}


def model():
    import shutil
    if not os.path.isdir(BRON):
        return 0
    for naam, doel in KOPIE.items():
        os.makedirs(os.path.dirname(doel), exist_ok=True)
        shutil.copyfile(os.path.join(BRON, naam), doel)
    return len(KOPIE)


def _w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def build(h=None):
    model()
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
    print(f"guhscape_ritme: model files copied from {BRON}, {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
