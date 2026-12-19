"""
1.13.1: the link with the phone game GuhGuh GO (Java: feature/guhguhgo; only app -> Minecraft).

build(h) writes the texts: the /guhs go command (koppel, status, ontkoppel), the chat lines of delivered rewards and the
six GuhGuh GO titles (names + hints for the Guhdex tab Titels). Dutch in nl_nl; the English is in
tools/lang/en/c521_guhguhgo.json, which _direct() writes, so a full make_resources run keeps it.

Standalone (no full regeneration; from the project root):  PYTHONPATH=tools python tools/features/guhguhgo.py
"""
import json
import os
import sys

G = "gui.guhs.guhguhgo."
T = "gui.guhs.titels."

# (Dutch, English)
TEKSTEN = {
    G + "hulp": ("GuhGuh GO: /guhs go koppel geeft je een code voor de app, /guhs go status laat zien of je gekoppeld bent, "
                 "/guhs go ontkoppel haalt de koppeling weg. Wat je in de app doet, levert hier titels en knuffels op!",
                 "GuhGuh GO: /guhs go koppel gives you a code for the app, /guhs go status shows whether you are linked, "
                 "/guhs go ontkoppel removes the link. What you do in the app earns titles and plushies here!"),
    G + "koppel.code": ("Typ deze code in GuhGuh GO bij Trainer → Minecraft koppelen: %s. Hij is %s minuten geldig. Njeg!",
                        "Type this code in GuhGuh GO under Trainer → Minecraft koppelen: %s. It works for %s minutes. Nyeg!"),
    G + "koppel.kopieer": ("Klik om de code te kopiëren", "Click to copy the code"),
    G + "koppel.al": ("Je bent al gekoppeld aan GuhGuh GO-trainer %s. Met deze code koppel je een ander GuhGuh GO-account, "
                      "maar typ dan eerst /guhs go ontkoppel.",
                      "You are already linked to GuhGuh GO trainer %s. This code links another GuhGuh GO account, "
                      "but type /guhs go ontkoppel first."),
    G + "status.ja": ("Gekoppeld aan GuhGuh GO-trainer %s. Al gekregen: %s, nog onderweg: %s. Vahoeg!",
                      "Linked to GuhGuh GO trainer %s. Received: %s, still on the way: %s. Wahoog!"),
    G + "status.nee": ("Nog niet gekoppeld aan GuhGuh GO. Typ /guhs go koppel en vul de code in de app in!",
                       "Not linked to GuhGuh GO yet. Type /guhs go koppel and enter the code in the app!"),
    G + "ontkoppel.ja": ("Ontkoppeld van GuhGuh GO. Je titels blijven gewoon van jou, vadsje.",
                         "Unlinked from GuhGuh GO. Your titles stay yours, chonky."),
    G + "ontkoppel.nee": ("Je was niet gekoppeld aan GuhGuh GO.", "You weren't linked to GuhGuh GO."),
    G + "uit": ("De GuhGuh GO-koppeling staat uit op deze server. Njeg...", "The GuhGuh GO link is off on this server. Nyeg..."),
    G + "onbereikbaar": ("GuhGuh GO is even niet bereikbaar. Probeer het zo nog eens, vadsje!",
                         "GuhGuh GO can't be reached right now. Try again in a bit, chonky!"),
    G + "wacht": ("Rustig aan, de guh is nog aan het typen. Probeer het zo nog eens!",
                  "Easy now, the guh is still typing. Try again in a moment!"),
    G + "titel.nieuw": ("Nieuwe titel uit GuhGuh GO: %s! Kies hem in je Guhdex (tab Titels).",
                        "New title from GuhGuh GO: %s! Pick it in your Guhdex (Titles tab)."),
    G + "item.nieuw": ("Cadeautje uit GuhGuh GO: %s! Vahoeg!", "A gift from GuhGuh GO: %s! Wahoog!"),
    G + "item.vol": ("Je tas zit vol, dus het ligt aan je voeten.", "Your bag is full, so it's at your feet."),
    # the six titles (ids fixed: the app sends them)
    T + "naam.go_pionier": ("GuhGuh GO-pionier", "GuhGuh GO Pioneer"),
    T + "hint.go_pionier": ("Koppel je account aan de app GuhGuh GO (/guhs go koppel).",
                            "Link your account to the GuhGuh GO app (/guhs go koppel)."),
    T + "naam.go_guhjager": ("Guhjager", "Guh Hunter"),
    T + "hint.go_guhjager": ("Vang 10 guhs in de app GuhGuh GO.", "Catch 10 guhs in the GuhGuh GO app."),
    T + "naam.go_omvadser": ("Omvadser", "Chonkifier"),
    T + "hint.go_omvadser": ("Laat in de app GuhGuh GO voor het eerst een guh omvadsen.",
                             "Let a guh evolve for the first time in the GuhGuh GO app."),
    T + "naam.go_eierbroeder": ("Eierbroeder", "Egg Brooder"),
    T + "hint.go_eierbroeder": ("Broed 5 Knabbeleieren uit in de app GuhGuh GO.", "Hatch 5 Nibble Eggs in the GuhGuh GO app."),
    T + "naam.go_maatje": ("Maatje voor altijd", "Buddy Forever"),
    T + "hint.go_maatje": ("Word Zielsguh-maatjes met een guh in de app GuhGuh GO.",
                           "Become soulguh buddies with a guh in the GuhGuh GO app."),
    T + "naam.go_kastelenridder": ("Kastelenridder", "Castle Knight"),
    T + "hint.go_kastelenridder": ("Verover Knuffelkastelen in de app GuhGuh GO. Komt binnenkort!",
                                   "Conquer Snuggle Castles in the GuhGuh GO app. Coming soon!"),
}

EN_OVERLAY = os.path.join("tools", "lang", "en", "c521_guhguhgo.json")


def build(h):
    for k, (nl, en) in TEKSTEN.items():
        h.lang(k, en, nl)


def _direct():
    """Only this module's outputs (no full make_resources run): its lang keys in nl_nl/en_us and its English overlay."""
    sys.path.insert(0, "tools")
    with open(EN_OVERLAY, "w", encoding="utf-8", newline="\n") as f:
        json.dump({k: en for k, (nl, en) in TEKSTEN.items()}, f, indent=2, ensure_ascii=False)
        f.write("\n")
    for taal, i in (("nl_nl", 0), ("en_us", 1)):
        p = os.path.join("src", "main", "resources", "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        d.update({k: v[i] for k, v in TEKSTEN.items()})
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")
    print(f"guhguhgo: {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
