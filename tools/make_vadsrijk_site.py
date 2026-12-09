"""
Builds guhs.nl/vadsrijk: the Vadsrijk section of the Guhs site (wiki, world map, guide, highscores, profiles, live info, patch
notes), NL + EN, and checks every link and picture (exit 1 when something doesn't resolve).

Local preview (the default): draft patch notes + noindex banner, live parts read https://live.guhs.nl/ (empty state while it is
not there), into <root>/site_build/vadsrijk:
    python tools/make_vadsrijk_site.py
    python -m http.server 8000 -d site_build        ->  http://localhost:8000/vadsrijk/
The real site (what tools/make_wiki_site.py --vadsrijk does): live data from live.guhs.nl, no drafts:
    python tools/make_vadsrijk_site.py --out docs/site/vadsrijk --live-url https://live.guhs.nl/ --echt
X-SITE: --open-zones N (default 1) publishes only the tutorial + zones 1..N (the server's zone gate); --open-zones 6 = everything.
113-wiki: zone 7 (Vadswatt) exists in the data now: --open-zones 6 leaves it out, --open-zones 7 = everything (Het Piep Paradijs, zone
"?" behind the spoiler step "Continent met geheimen", included while it is open in the game: GrauweNevel.PARADIJS_OPEN, see paradijs.py).
120-wiki: zone 8 (Het Ridderrijk) and zone 9 (Het Opengeslagen Boek): --open-zones 7 leaves both out, 8 leaves zone 9 out, 9 = everything.
Their story reveals (the raid, who the Das really is, the hidden fairy tale, the word under the dog-ear) follow onthulling.py.
125-z10-wiki: zone 10 (De Holle Berg): --open-zones 9 leaves it out completely, 10 = everything. Its reveals (Het Vergeten Rijk, Nogdieper,
the kitchen kitten, the Duim's letter, the Bergeshart) follow onthulling.py too.
126-z11-wiki: zone 11 (Het Keizerrijk): --open-zones 10 leaves it out completely, 11 = everything. Its spoiler rule (nothing of hq14+: the
Keizer as a kitten, the Kinderbriefjes, the raid, the finale) holds at every setting: onthulling.py takes it out of the data, nevel.py
keeps the burcht's middle off the map.

Inputs (all in the repo): quests*.json, lang, POI_*.md, tools/features/vadsrijk*_npc_wiki.py, docs/patchnotes/*.md,
docs/wiki/vadsrijk_runtime.json (the mod's WikiExport dump) and docs/wiki/vadsrijk_kaart/ (the map tiles of
tools/wiki_site/vadsrijk/kaart.py). After the world layout moves: regenerate the map + POI files, then kaart.py, then the runtime
dump (runGameTestServer -Pgt=VadsrijkWeb), then this.
"""
import argparse
import json
import os
import shutil
import sys
import time

LIVE_URL = "https://live.guhs.nl/"   # W-SITE: served by Caddy on the game server (see LIVE_DATA_PLAN.md)
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from wiki_site import check  # noqa: E402
from wiki_site.vadsrijk.bron import Bron  # noqa: E402
from wiki_site.vadsrijk.pages import Bouwer  # noqa: E402


OPEN_ZONES = 1   # X-SITE: the public release opens the tutorial + zone 1 only (the mod's zone gate); raise it with the mod


def bouw(root, out, live_url=None, echt=False, wiki_url="https://guhs.nl/wiki/", site_url="https://guhs.nl/", stil=False, noindex=None,
         open_zones=None, komt_eraan=None):
    """Builds the section into `out`; returns (pages written, notes). Used by make_wiki_site.py too.
    X-SITE: open_zones (default OPEN_ZONES = 1): only the tutorial + zones 1..N are published (pages, data, map, pictures);
    later zones are one "Binnenkort: nieuwe zones" card. poort.MAX_ZONE (11) = the full site; 6 = everything up to Het Zijdeland."""
    from wiki_site.vadsrijk import poort
    n_open = max(1, min(poort.MAX_ZONE, int(open_zones if open_zones is not None else OPEN_ZONES)))
    t0 = time.time()
    root = os.path.abspath(root)
    out = os.path.abspath(out)
    bron = Bron(root)
    volledig = bron.build()
    data = poort.filter_data(volledig, n_open)   # X-SITE
    from wiki_site.site import MOD_VERSION
    if not echt:   # U-SITE: a preview shows the newest (draft) patch-note version, e.g. 1.10.0
        import re as _re
        pn = os.path.join(root, "docs", "patchnotes")
        vs = [f[:-3] for f in (os.listdir(pn) if os.path.isdir(pn) else []) if _re.fullmatch(r"\d+(\.\d+)+\.md", f)]
        if vs:
            MOD_VERSION = max(vs + [MOD_VERSION], key=lambda v: tuple(int(x) for x in _re.findall(r"\d+", v)))
    if komt_eraan:   # SITE-LIVE: the header badge names the coming version, not the one on the server today
        MOD_VERSION = f"{komt_eraan} (binnenkort)"
    if os.path.isdir(out):
        for _ in range(5):   # (Windows: a file indexer/AV can hold a folder for a moment)
            shutil.rmtree(out, ignore_errors=True)
            if not os.path.exists(out):
                break
            time.sleep(1)
    os.makedirs(out, exist_ok=True)
    kaart_bron = os.path.join(root, "docs", "wiki", "vadsrijk_kaart")
    kaart = None
    if os.path.exists(os.path.join(kaart_bron, "kaart.json")):
        kaart = json.load(open(os.path.join(kaart_bron, "kaart.json"), encoding="utf-8"))
        # X-SITE: only the tiles of the open zones (later zones transparent); the map frame shrinks to them
        raam = poort.tegels(os.path.join(kaart_bron, "tegels"), os.path.join(out, "kaart", "tegels"), kaart, volledig, n_open)
        if raam:   # (115-kaart: also without the mist, the first view and the outlines of closed zones)
            kaart = dict(kaart, **raam)
            if "x0" in raam:   # (120-wiki: the continent gate keeps the frame and its tile bounds)
                kaart.pop("grenzen", None)
    else:
        bron.notes.append("no map tiles (docs/wiki/vadsrijk_kaart): run python tools/wiki_site/vadsrijk/kaart.py")
    live_url = live_url or LIVE_URL   # W-SITE: no sample data any more; the real endpoint (friendly empty state when unreachable)
    b = Bouwer(data, root, out, live_url, False, wiki_url, site_url, kaart_bron, concepten=not echt, versie=MOD_VERSION,
               noindex=(not echt) if noindex is None else noindex,   # U-SITE: previews are noindex + carry a banner
               volledig=volledig, open_zones=n_open, komt_eraan=komt_eraan or False)   # SITE-LIVE
    b.kaart = kaart
    pages = b.alles()
    if n_open < poort.MAX_ZONE:   # X-SITE: later zones are not published at all
        n_strip = poort.strip_html(out, n_open)
        n_weg = poort.ruim_beelden(out)
        b.notities.append(f"open zones: tutorial + 1..{n_open} ({n_strip} pages trimmed, {n_weg} unused pictures removed)")
    res = check.check(out)
    size = sum(os.path.getsize(os.path.join(d, f)) for d, _, fs in os.walk(out) for f in fs)
    if not stil:
        print(f"Vadsrijk site -> {out}  ({time.time() - t0:.0f} s)")
        print(f"  pages: {len(pages)}; quests {len(data['quests'])}, npcs {len(data['npcs'])}, creatures {len(data['wezens'])}, bosses {len(data['bazen'])}, "
              f"items {len(data['items'])} ({len(b.iconen)} with an icon), map points {len(data['punten'])}, secrets counted {sum(data['geheimen'].values())}")
        print(f"  open zones: {n_open}{' (full site)' if n_open >= poort.MAX_ZONE else ' (later zones not published)'}")
        print(f"  runtime dump: {'yes' if data['meta']['runtime'] else 'NO'}; map tiles: {'yes' if kaart else 'NO'}; live: {live_url}")
        print(f"  links checked: {res['links']} links + {res['images']} pictures -> {len(res['broken'])} broken; size {size / 1e6:.1f} MB")
        for n in bron.notes + b.notities:
            print("  note:", n)
        for x in res["broken"][:40]:
            print("  BROKEN:", *x)
    return pages, res


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--root", default=os.path.dirname(HERE))
    ap.add_argument("--out", default=None, help="default: <root>/site_build/vadsrijk")
    ap.add_argument("--live-url", default=None, help="where the live JSON is (default https://live.guhs.nl/)")
    ap.add_argument("--echt", action="store_true", help="the real site: no drafts, no preview banner, indexable")
    ap.add_argument("--open-zones", type=int, default=OPEN_ZONES,
                    help=f"publish the tutorial + zones 1..N only (default {OPEN_ZONES}, like the server's zone gate; 11 = everything)")
    ap.add_argument("--noindex", action="store_true", help="robots noindex + the preview banner, also with --echt")
    ap.add_argument("--komt-eraan", default=None, metavar="VERSIE",
                    help="SITE-LIVE: with --echt, the real indexable site before the mod is out: a 'komt eraan in Guhs VERSIE' banner, "
                         "the version badge says VERSIE (binnenkort) and the patch notes stay unpublished")
    a = ap.parse_args()
    out = a.out or os.path.join(a.root, "site_build", "vadsrijk")
    _, res = bouw(a.root, out, a.live_url, a.echt, noindex=True if a.noindex else None, open_zones=a.open_zones, komt_eraan=a.komt_eraan)
    return 1 if res["broken"] else 0


if __name__ == "__main__":
    sys.exit(main())
