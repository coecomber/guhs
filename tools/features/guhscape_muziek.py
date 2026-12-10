"""
Guhscape (1.14), slice muziek (Java: feature/guhscape/muziek; see guhscape/muziek/MUZIEK.md and MECHANIEK 15).

Writes:
  - the 7 tracks (OGG Vorbis, made by guhscape/muziek/_bron/maak_muziek.py, committed as binaries) copied from
    MineScapeStory/guhscape/muziek/<id>.ogg into assets/guhs/sounds/guhscape/muziek/<id>.ogg (only when changed)
  - sounds.json: one streamed event per track, guhs:guhscape.muziek.<id>, no subtitle (music)
  - the texts of the slice (Dutch; en_us gets the same Dutch, as the Guhscape brief says): guhscape.muziek.*

A new recording: put it over guhscape/muziek/<id>.ogg (same name) and run this again. Standalone (from the project root):
    PYTHONPATH=tools python tools/features/guhscape_muziek.py [<folder with the oggs>]
"""
import filecmp
import json
import os
import shutil
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HIER))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
DOEL = os.path.join(A, "sounds", "guhscape", "muziek")
BRON = os.path.join(os.path.dirname(ROOT), "guhscape", "muziek")
G = "guhscape.muziek."

# id (= file name = sound event guhs:guhscape.muziek.<id>) -> (title in the music list, hint while locked). Order = GsMuziekNummer.
NUMMERS = {
    "inloggen": ("Guhscape", "Speelt bij het inloggen."),
    "guhschool": ("Guhschool", "Op een eilandje voor de kust, waar je alles leert..."),
    "knabbelstede": ("Knabbelstede", "In de beginstad, onder de torens van de Hertogsburcht..."),
    "de_hoofdstad": ("Tikkerdam", "Waar de Grote Tikker de tijd wegtikt..."),
    "bos_en_mijnberg": ("Knorrewoud en Knaagberg", "Diep in het bos, of onder de berg..."),
    "de_kust": ("De Zilte Kust", "Ergens bij de kust, waar het naar zout ruikt..."),
    "het_woestijnrandje": ("De Dorre Rand", "Waar het zand warm onder je pootjes wordt..."),
}

TEKSTEN = {
    G + "vrijgespeeld": "Je hebt een nieuw deuntje vrijgespeeld: %s!",
    G + "knop": "Muzieklijst »",
    G + "titel": "Muziek",
    G + "terug": "Terug",
    G + "stil": "Er speelt nu niks.",
    G + "speelt": "Nu: %s",
    G + "op_slot": "???",
    G + "tip_klik": "Klik om dit deuntje af te spelen.",
    G + "tip_speelt": "Dit deuntje speelt nu. Njeg!",
    G + "modus": "Modus: %s",
    G + "modus.automatisch": "Automatisch",
    G + "modus.automatisch.uitleg": "Speelt het deuntje van het gebied waar je loopt.",
    G + "modus.handmatig": "Handmatig",
    G + "modus.handmatig.uitleg": "Speelt het deuntje dat je aanklikt, steeds opnieuw.",
    G + "modus.willekeurig": "Willekeurig",
    G + "modus.willekeurig.uitleg": "Speelt je vrijgespeelde deuntjes door elkaar.",
    G + "modus.klik": "Klik om te wisselen.",
    G + "volume": "Volume: %s%%",
    G + "volume_uit": "Volume: uit",
    G + "volume_tip": "Klik op de balk om het volume te kiezen.",
    G + "volume_tip2": "Helemaal links is uit. De Muziek-schuif van Minecraft telt ook mee.",
    G + "aantal": "Vrijgespeeld: %s van %s",
}
for _id, (_titel, _hint) in NUMMERS.items():
    TEKSTEN[G + "nummer." + _id] = _titel
    TEKSTEN[G + "hint." + _id] = _hint


def oggs(bron):
    os.makedirs(DOEL, exist_ok=True)
    n = 0
    for nid in NUMMERS:
        van, naar = os.path.join(bron, nid + ".ogg"), os.path.join(DOEL, nid + ".ogg")
        if not os.path.isfile(van):
            if not os.path.isfile(naar):
                print(f"guhscape_muziek: MISSING {van}")
            continue
        if not os.path.isfile(naar) or not filecmp.cmp(van, naar, shallow=False):
            shutil.copyfile(van, naar)
            n += 1
    return n


def _json(p, fn):
    with open(p, encoding="utf-8") as f:
        d = json.load(f)
    fn(d)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(d, f, indent=2, ensure_ascii=False)
        f.write("\n")


def sounds():
    def patch(d):
        for nid in NUMMERS:
            d[G + nid] = {"sounds": [{"name": f"guhs:guhscape/muziek/{nid}", "stream": True}]}
    _json(os.path.join(A, "sounds.json"), patch)


def lang():
    for taal in ("nl_nl", "en_us"):
        _json(os.path.join(A, "lang", f"{taal}.json"), lambda d: d.update(TEKSTEN))


if __name__ == "__main__":
    n = oggs(sys.argv[1] if len(sys.argv) > 1 else BRON)
    sounds()
    lang()
    groot = sum(os.path.getsize(os.path.join(DOEL, f)) for f in os.listdir(DOEL) if f.endswith(".ogg"))
    print(f"guhscape_muziek: {n} ogg copied, {len(NUMMERS)} sound events, {len(TEKSTEN)} texts, {groot / 1e6:.2f} MB of music")
