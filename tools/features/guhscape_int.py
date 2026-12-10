"""
1.14 Guhscape POC, integration of kern + ui (Java: feature/guhscape/GsKoppeling, client/GsKoppelingClient).
Only the few texts the integration adds; nl_nl and en_us both get the Dutch text (Guhscape brief).

Standalone (from the project root): PYTHONPATH=tools python tools/features/guhscape_int.py
"""
import json
import os

A = os.path.join("src", "main", "resources", "assets", "guhs")

TEKSTEN = {
    "gui.guhs.guhscape.eet_heelt": "Dat smaakt vahoeg. Je voelt je een stuk beter.",
}


def lang():
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", taal + ".json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update(TEKSTEN)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")


if __name__ == "__main__":
    lang()
    print(f"guhscape_int: {len(TEKSTEN)} texts")
