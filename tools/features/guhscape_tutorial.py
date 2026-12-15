"""
1.14 Guhscape, golf 3: the Guhschool TUTORIAL (agent tutorial). Java: feature/guhscape/guhschool (GsTutorial, GsTutorialStations,
GsTutorialGesprekken, GsTutorialPlekken, GsTutorialQuest, GsTT).

  - EVERY T("key", "Dutch text") found in feature/guhscape/guhschool/**.java (the Dutch text in the code is the source; key
    gui.guhs.guhscape.guhschool.tut.<key>; files that use GsTT.T). The same key with two different texts is an error.
  - the few keys the tutorial needs in skills-dorp's namespace (place GS: the practice stall / chest, the mini course).

Standalone (from the project root): python tools/features/guhscape_tutorial.py
(nl_nl and en_us both get the Dutch texts, as the Guhscape brief says; also writes tools/lang/en/guhscape_tutorial.json)
"""
import json
import os
import re
import sys

A = os.path.join("src", "main", "resources", "assets", "guhs")
JAVA = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "guhscape", "guhschool")
T_RE = re.compile(r'\bT\(\s*"([a-z0-9_.]+)"\s*,\s*"((?:[^"\\]|\\.)*)"', re.S)

DORP = {
    "gui.guhs.guhscape.dorp.plek.oefenkraam": "Oefenkraampje",
    "gui.guhs.guhscape.dorp.eigenaar.oefenkraam": "Kramer Achterdocht",
    "gui.guhs.guhscape.dorp.plek.oefenkistje": "Oefenkistje",
    "gui.guhs.guhscape.dorp.plek.gs_balk": "Evenwichtsbalk",
    "gui.guhs.guhscape.dorp.plek.gs_stenen": "Stapstenen",
    "gui.guhs.guhscape.dorp.plek.gs_zigzag": "Zigzag",
    "gui.guhs.guhscape.dorp.plek.gs_vlag": "Vlaggetje",
    "gui.guhs.guhscape.dorp.actie.aantikken": "Aantikken",
    "gui.guhs.guhscape.dorp.baan.begin.gs_balk": "Je zet je pootjes op de evenwichtsbalk...",
    "gui.guhs.guhscape.dorp.baan.begin.gs_stenen": "Je springt van steen naar steen...",
    "gui.guhs.guhscape.dorp.baan.begin.gs_zigzag": "Je klautert over de zigzag...",
    "gui.guhs.guhscape.dorp.baan.begin.gs_vlag": "Je tikt het vlaggetje aan. Hupsakee!",
}


def java_teksten():
    uit, fout = {}, []
    for root, _, files in os.walk(JAVA):
        for f in files:
            if not f.endswith(".java"):
                continue
            src = open(os.path.join(root, f), encoding="utf-8").read()
            if "GsTT.T" not in src and "class GsTT" not in src and not f.startswith("GsTutorial"):
                continue
            src = re.sub(r"/\*.*?\*/", "", src, flags=re.S)   # (not the examples in javadoc)
            for m in T_RE.finditer(src):
                k = "gui.guhs.guhscape.guhschool.tut." + m.group(1)
                v = bytes(m.group(2), "utf-8").decode("unicode_escape").encode("latin-1").decode("utf-8")
                if k in uit and uit[k] != v:
                    fout.append(f"{k}: '{uit[k]}' vs '{v}' ({f})")
                uit[k] = v
    return uit, fout


def _w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def main():
    teksten = dict(DORP)
    uit, fout = java_teksten()
    if fout:
        print("SAME KEY, DIFFERENT TEXT:")
        for f in fout:
            print("  " + f)
        sys.exit(1)
    teksten.update(uit)
    _w(os.path.join("tools", "lang", "en", "guhscape_tutorial.json"), dict(sorted(teksten.items())))
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(teksten)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhscape_tutorial: {len(teksten)} texts")


if __name__ == "__main__":
    main()
