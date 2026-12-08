"""
One-off (zone 11, slice rijden): the PROVISIONAL draisine net, a snapshot of the land slice's pipe tracks ("leidingen" of
data/guhs/vadsrijk/zone11/plekken/land.json: per pipe the rail polyline "spoor" [x, y, z] (every 4th rail cell), the rail ends "stops",
the crossing stairs "trappen" and the slab ramps "hellingen" at stations and camps) -> data/guhs/vadsrijk/zone11/rijdieren/draisinenet.json.
At runtime zone11.rijdieren.Draisinenet reads land.json itself when it has "leidingen" (after the merge of 126-z11-land) and only falls back
to this snapshot otherwise; so run this again only to refresh the fallback.
usage (project root): python tools/features/z11rijdieren/maak_net.py [path/to/land.json]
"""
import json
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
UIT = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "rijdieren", "draisinenet.json")


def main():
    bron = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "vadsrijk", "zone11", "plekken", "land.json")
    with open(bron, encoding="utf-8") as f:
        land = json.load(f)
    lei = land["leidingen"]
    os.makedirs(os.path.dirname(UIT), exist_ok=True)
    with open(UIT, "w", encoding="utf-8", newline="\n") as f:
        json.dump({"_": "PROVISIONAL snapshot of land.json 'leidingen' (tools/features/z11rijdieren/maak_net.py); land.json wins at runtime",
                   "leidingen": lei}, f, separators=(",", ":"))
        f.write("\n")
    print(UIT, {k: len(v["spoor"]) for k, v in lei.items()})


if __name__ == "__main__":
    main()
