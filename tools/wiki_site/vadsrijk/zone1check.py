"""
W-SITE: checks that the built site shows nothing beyond zone 1 at the default spoiler setting (data-zonetot="1").
It works out which text in <main> is visible under the CSS rules (elements with data-zone>1 hidden, their .verstopt-zone note
shown; [hidden], the other language, script/style hidden). Then it looks for names of zone 2-6 things (zones, areas, bosses,
creatures, items, NPCs, quests) that are not also zone-1 names.

    python tools/wiki_site/vadsrijk/zone1check.py [site_build/vadsrijk]
Exit 1 when something leaks. Pages whose whole subject is beyond zone 1 must show only the "hidden by your spoiler setting" note.

X-SITE release check (the public build with --open-zones N publishes nothing of zones > N):
    python tools/wiki_site/vadsrijk/zone1check.py --release [--open-zones 1] [--dir <built site>]
Without --dir it first builds the section with --open-zones N (real settings: --echt, plus the draft patch notes so those are
checked too) into site_build/vadsrijk-release. Then it greps EVERY published file (html incl. attributes and the English half,
js, json, css, xml, txt) for the names of zone N+1..6 things (zones NL+EN, areas, bosses, creatures, items, NPCs, quests, lore,
secrets, map points, puzzles, guide topics, sets, the raid), checks every file NAME (pages, pictures, tiles) for their slugs,
and lists the pictures. 115-kaart: every map tile must be empty, and every position in the data absent, where nevel.kaartdiepte
says the map hides the world (behind the Grauwe nevel, in the closed paradise, in a zone > N). The names come from the FULL data (Bron), not from the published JSON. Exit 1 on any leak.

Het Piep Paradijs (zone "?", the spoiler step "Continent met geheimen", data-zone 99): part of --release. Published (--open-zones 7, open
in the game): no page may show one of its names below that step (every step, NL and EN, the whole page with titles, alt texts and
placeholders), the default map + vadsrijk.json + vertaal.js know nothing of it, its tiles and data are never named by a page, and with
the step its own pages do show it. Not published: no file says anything about it at all.
"""
import json
import os
import re
import sys
from html.parser import HTMLParser

# Names that zone-1 GAME text itself already says (so not a site spoiler), or that collide with a zone-1 name:
OOK_IN_ZONE1 = {
    "Vahoegnir": "the story premise: zone-1 quests, the zone-1 lore and the Grootmeester talk about the grey dragon",
    "De Schemerwortel": "Stalmeester Hoefje (Knuffelkamp) says you pick your Pluimguh there",
    "Bolletje": "also the name of a zone-1 cuddly toy (secret) and a zone-1 quest text",
}
# Pages that summarise the whole update on purpose (the release notes of 1.10.0)
OVERSLAAN = ("patchnotes/",)

VOID = {"img", "br", "input", "meta", "link", "hr", "source", "wbr", "area", "col", "embed", "param", "track"}


class Zicht(HTMLParser):
    """The visible text at spoiler step `tot`: of <main>, or (heel) of the whole page with its title, description and attributes."""

    def __init__(self, tot=1, taal="nl", heel=False):
        super().__init__(convert_charrefs=True)
        self.stack, self.inmain, self.tekst = [], int(heel), []
        self.tot, self.anders, self.heel = tot, "en" if taal == "nl" else "nl", heel

    def handle_starttag(self, tag, attrs):
        a = dict(attrs)
        if self.heel and not any(w for _, w in self.stack):
            z = a.get("data-zone")
            if not (z and z.isdigit() and int(z) > self.tot) and a.get("lang") != self.anders:
                self.tekst += [a[k] for k in ("title", "alt", "placeholder", "aria-label", "content", "label") if a.get(k)]
        if tag in VOID:
            if tag == "img" and self.inmain and not any(self.stack) and a.get("alt"):
                self.tekst.append(a["alt"])
            return
        kl = (a.get("class") or "").split()
        z = a.get("data-zone")
        weg = "zonder-pp" in kl and self.tot >= 99
        if z and z.isdigit():
            if "verstopt-zone" in kl:
                weg = int(z) <= self.tot
            else:
                weg = int(z) > self.tot
        if "hidden" in a and not self.heel or tag in ("script", "style", "template", "noscript") or a.get("lang") == self.anders and tag != "html":
            weg = True
        if tag == "main":
            self.inmain += 1
        self.stack.append((tag, weg))

    def handle_endtag(self, tag):
        if tag in VOID:
            return
        while self.stack:
            t, _ = self.stack.pop()
            if t == "main":
                self.inmain -= 1
            if t == tag:
                break

    def handle_data(self, data):
        if self.inmain and not any(w for _, w in self.stack):
            self.tekst.append(data)


def _slug(x):
    return re.sub(r"[^a-z0-9]+", "-", x.lower()).strip("-")


def release(argv):
    import argparse
    import time
    here = os.path.dirname(os.path.abspath(__file__))
    repo = os.path.abspath(os.path.join(here, "..", "..", ".."))
    ap = argparse.ArgumentParser(prog="zone1check.py --release")
    ap.add_argument("--release", action="store_true")
    ap.add_argument("--open-zones", type=int, default=1)
    ap.add_argument("--dir", default=None, help="an already built site (default: build one into site_build/vadsrijk-release)")
    ap.add_argument("--root", default=repo)
    a = ap.parse_args(argv)
    sys.path.insert(0, os.path.join(a.root, "tools"))
    from wiki_site.vadsrijk.bron import Bron
    from wiki_site.vadsrijk import poort
    t0 = time.time()
    site = a.dir
    if not site:
        import make_vadsrijk_site
        site = os.path.join(a.root, "site_build", "vadsrijk-release")
        # the real settings, but WITH the draft patch notes (echt=False would add the preview banner + noindex: harmless here)
        make_vadsrijk_site.bouw(a.root, site, echt=False, open_zones=a.open_zones, stil=True)
    full = Bron(a.root).build()
    namen = poort.later_namen(full, a.open_zones)
    vol = a.open_zones >= poort.PP_VANAF   # (120-wiki: published from zone 7 on, also while zone 8/9 are still closed)
    if vol:   # (Het Piep Paradijs is published behind its own spoiler step: paradijslek checks that)
        namen = {x: w for x, w in namen.items() if w != "zone99"}
    pat = poort.patroon(namen)
    slugs = {}
    for x, w in namen.items():
        sl = _slug(x)
        if len(sl) >= 6:
            slugs[sl] = (x, w)
    # ids of later things whose page/picture file names would give them away
    for k in ("bazen", "wezens", "items", "npcs", "quests"):
        for x in full.get(k, []):
            if poort.znr(x.get("zone")) > a.open_zones and not (vol and x.get("zone") == poort.stijl.PARADIJS_ZONE):
                for i in (x.get("id"), x.get("kort")):
                    if i and len(i) >= 6:
                        # (120-wiki: also an open thing's id without its zone prefix: zone 5's NPC z5_inktvlek is not zone 9's Inktvlek)
                        vroeg = any(i in (y.get("id") or "", y.get("kort") or "", re.sub(r"^z\d_", "", y.get("id") or ""))
                                    or (y.get("kort") or "").endswith("_" + i)   # (126-z11-wiki: zone 10's persknecht_stempelaar vs 11's stempelaar)
                                    for kk in ("bazen", "wezens", "items", "npcs", "quests")
                                    for y in full.get(kk, []) if poort.znr(y.get("zone")) <= a.open_zones)
                        if not vroeg:
                            slugs.setdefault(_slug(i), (i, f"{k} id zone{poort.znr(x.get('zone'))}"))
    spat = re.compile(r"(?<![a-z0-9])(" + "|".join(re.escape(x) for x in sorted(slugs, key=len, reverse=True)) + r")(?![a-z0-9])") if slugs else None
    lek_tekst, lek_naam, n_files, beelden = [], [], 0, []
    for dp, _, fs in os.walk(site):
        for f in fs:
            pth = os.path.join(dp, f)
            rel = os.path.relpath(pth, site).replace("\\", "/")
            n_files += 1
            if rel.startswith(("img/", "patchnotes/img/")):
                beelden.append(rel)
            stam = rel.rsplit(".", 1)[0].lower().replace("_", "-")
            if spat and spat.search(stam):
                lek_naam.append((rel, spat.search(stam)[1]))
            if f.endswith((".html", ".js", ".json", ".css", ".xml", ".txt", ".md", ".svg")):
                import html as _h
                t = _h.unescape(open(pth, encoding="utf-8", errors="replace").read())
                g = sorted(set(pat.findall(t))) if pat else []
                if g:
                    lek_tekst.append((rel, g))
    print(f"zone1check --release: open zones 1..{a.open_zones}; {n_files} published files ({len(beelden)} pictures) in {site}")
    print(f"  {len(namen)} later-zone names + {len(slugs)} file-name slugs checked ({time.time() - t0:.0f} s)")
    print(f"  text leaks: {len(lek_tekst)} files; file-name leaks: {len(lek_naam)}")
    for rel, g in sorted(lek_tekst)[:120]:
        print("  LEAK", rel, "|", ", ".join(f"{x} ({namen[x]})" for x in g[:8]) + (" ..." if len(g) > 8 else ""))
    for rel, x in sorted(lek_naam)[:60]:
        print("  NAME", rel, "|", x, slugs[x][1])
    lek_kaart = kaartlek(site, a.root, a.open_zones)
    lek_pp = paradijslek(site, a.root, full)
    # 120-wiki: the reveals of zone 8 and 9 (onthulling.py): never readable without a click, never in a data file
    from wiki_site.vadsrijk import onthulling
    lek_o = onthulling.lek(site, a.open_zones)
    for rel, g in lek_o[:60]:
        print("  REVEAL LEAK", rel, "|", ", ".join(f"{w} ({k})" for w, k in g))
    print(f"  reveals (zone 8 raid/Brie, Doornguhsje, the weavers, the dog-ear's word, the page text): {len(lek_o)} files with a leak")
    return 1 if (lek_tekst or lek_naam or lek_kaart or lek_pp or lek_o) else 0


# ---- Het Piep Paradijs -------------------------------------------------------------------------------------------------------
# the rumours: game texts of the continent that name the place on purpose (nobody knows where it is)
GERUCHTEN = re.compile(r"^(npcs/nl-|quests/z7-nl-)")
PP_NIET = {"Bloesemthee"}   # also the name of something elsewhere (zone 3's potion)


def paradijs_namen(full, root):
    """Every name that only belongs to Het Piep Paradijs: {name: what}."""
    from wiki_site.vadsrijk import paradijs
    lang = json.load(open(os.path.join(root, "src", "main", "resources", "assets", "guhs", "lang", "nl_nl.json"), encoding="utf-8"))
    uit, elders = {}, set()
    for k, veld in (("zones", "naam"), ("gebieden", "naam"), ("bazen", "naam"), ("wezens", "naam"), ("items", "naam"), ("npcs", "naam"), ("quests", "titel"), ("punten", "naam"),
                    ("huisdieren", "naam"), ("rijdieren", "naam"), ("geheimen_lijst", "naam")):
        for x in full.get(k, []):
            n = (x.get(veld) or "").strip()
            if paradijs.is_pp(x) or x.get("zone") == paradijs.ZONE:
                if len(n) >= 5 and not x.get("gewoon"):
                    uit.setdefault(n, k)
            else:
                elders.add(n)
    for k, v in lang.items():
        if re.match(r"vadsrijk\.pp_leven\.(plek\.|doen\.\w+$|koor\.titel$|cat\.(kleedje|vriendjes)$)", k) or re.match(r"vadsrijk\.ambacht\.groep\.pp_", k):
            uit.setdefault(v, "plek")
        elif re.match(r"item\.guhs\.vr_amb_(paradijsbloesem|piepkers|piepkaasje|paradijshoning|parelkoi|eten_paradijstaartje|eten_piepkaasfondue)$", k):
            uit.setdefault(v, "item")
    for x in ("Piep Paradijs", "Pieppiep Paradijs", "Pluiseenhoorn", "Knuffelalbum", "knuffelalbum", "Bloemenkransje", "Muisjesoortjes", "Roze oorstrikje", "Vriend van het Paradijs"):
        uit.setdefault(x, "vast")
    return {n: w for n, w in uit.items() if n not in PP_NIET and n.strip() and w != "npcs" or w == "npcs" and n not in elders and not any(n in e for e in elders)}


def paradijslek(site, root, full):
    from wiki_site.vadsrijk import paradijs
    namen = paradijs_namen(full, root) if any(z["nr"] == 99 for z in full["zones"]) else {x: "vast" for x in ("Piep Paradijs", "Pluiseenhoorn", "Knuffelalbum", "Bloemenkransje", "Muisjesoortjes")}
    pat = re.compile(r"(?<!\w)(?:" + "|".join(re.escape(n) for n in sorted(namen, key=len, reverse=True)) + r")(?!\w)")
    uit = os.path.exists(os.path.join(site, "zones", paradijs.ZONE + ".html"))
    lek = []

    def gevonden(rel, tekst):
        g = sorted(set(pat.findall(tekst)))
        if GERUCHTEN.match(rel):
            g = [x for x in g if not x.endswith("Piep Paradijs")]
        return g
    paginas = [os.path.relpath(os.path.join(dp, f), site).replace("\\", "/") for dp, _, fs in os.walk(site) for f in fs if f.endswith(".html")]
    eigen, met = 0, 0
    for rel in paginas:
        t = open(os.path.join(site, rel), encoding="utf-8").read()
        if not uit:
            import html as _h
            if gevonden(rel, _h.unescape(t)) or 'value="g"' in t:
                lek.append((rel, "not published, but", gevonden(rel, _h.unescape(t))[:6]))
            continue
        if re.search(r"kaart/paradijs|kaart_paradijs|paradijs\.json", t):
            lek.append((rel, "names the map layer", []))
        zicht = {}
        for tot in (1, 2, 3, 4, 5, 98, 99):
            for taal in ("nl", "en"):
                p = Zicht(tot, taal, heel=True)
                p.feed(t)
                zicht[tot] = re.sub(r"\s+", " ", " ".join(p.tekst))
                g = gevonden(rel, zicht[tot])
                if g and tot < 99:
                    lek.append((rel, f"step {tot} {taal}", g[:6]))
        is_eigen = re.search(r'data-titel="', t) is not None
        if is_eigen:
            eigen += 1
            if len(zicht[99]) <= len(zicht[98]) + 40 and "http-equiv" not in t:
                lek.append((rel, "shows nothing with the step", []))
            if 'name="robots"' not in t:
                lek.append((rel, "no noindex", []))
        elif len(zicht[99]) > len(zicht[98]) + 3:
            met += 1
    for f in ("kaart.js", "vadsrijk.json", "vertaal.js"):
        t = open(os.path.join(site, "data", f), encoding="utf-8").read()
        g = [x for x in gevonden("data/" + f, t) if not x.endswith("Piep Paradijs")]
        n = len(re.findall("Piep Paradijs", t))
        mag = {"kaart.js": 0, "vertaal.js": 1 if uit else 0}.get(f, None)   # (vertaal.js: "zone:zone_piep", the profile of a player who found it; vadsrijk.json: the rumours)
        if f == "vadsrijk.json":
            d = json.loads(t)
            n = sum(len(re.findall("Piep Paradijs", json.dumps(x, ensure_ascii=False))) for k, v in d.items() if isinstance(v, list) for x in v
                    if not (isinstance(x, dict) and re.match(r"(z7_)?nl_|zone[67]_?", str(x.get("id") or x.get("zone") or ""))))
            mag = 0
        if g or n > mag:
            lek.append(("data/" + f, "names", g[:8] or [f"Piep Paradijs x{n}"]))
        if re.search(r'"(?:zone|id)":\s*"(?:zone_piep|pp_)', t):
            lek.append(("data/" + f, "has its ids", []))
    tegels = [f for dp, _, fs in os.walk(os.path.join(site, "kaart", "paradijs")) for f in fs]
    for rel in ("data/kaart_paradijs.js", "data/paradijs.json"):
        if os.path.exists(os.path.join(site, rel)) != uit:
            lek.append((rel, "missing" if uit else "published", []))
    if bool(tegels) != uit:
        lek.append(("kaart/paradijs", f"{len(tegels)} tiles", []))
    if uit:
        if eigen < 60 or met < 8:
            lek.append(("the site", f"only {eigen} own pages + {met} shared pages show the Paradise with the step", []))
        kj = open(os.path.join(site, "data", "kaart_paradijs.js"), encoding="utf-8").read()
        d = json.loads(kj[kj.index("{"):].rstrip().rstrip(";"))
        if not (d["zones"] and d["zones"][0]["omtrek"] and d["punten"] and d["questgevers"] and d["geheimpunten"]):
            lek.append(("data/kaart_paradijs.js", "incomplete", []))
        from wiki_site.vadsrijk import nevel
        if nevel.SITE_TOONT_PARADIJS:
            lek.append(("nevel.py", "SITE_TOONT_PARADIJS must stay False: the default map hides the basin", []))
    for x in lek[:80]:
        print("  PARADISE LEAK", *x)
    print(f"  paradise ({'published' if uit else 'not published'}): {len(namen)} names, {len(paginas)} pages x 6 steps x 2 languages, {eigen} own + {met} shared pages with the step, "
          f"{len(tegels)} extra map tiles -> {len(lek)} leaks")
    return len(lek)


def kaartlek(site, root, n):
    """115-kaart: the map gate on the published files. Returns the number of leaks (printed)."""
    import numpy as np
    from PIL import Image
    from wiki_site.vadsrijk import nevel
    nv = nevel.Nevel(root)
    lek, tegels = 0, 0
    basis = os.path.join(site, "kaart", "tegels")
    for dp, _, fs in os.walk(basis):
        for f in fs:
            zs, xs = os.path.relpath(dp, basis).replace("\\", "/").split("/")
            s, ix, iy = 2.0 ** int(zs), int(xs), int(f.split(".")[0])
            g = (np.arange(256) + 0.5) / s
            X, Z = np.meshgrid(ix * 256 / s + g, iy * 256 / s + g)
            if X.max() < nv.doos[0]:
                continue
            tegels += 1
            d = nv.kaartdiepte(X[::4, ::4], Z[::4, ::4], n)
            d = d.repeat(4, 0).repeat(4, 1)
            alfa = np.array(Image.open(os.path.join(dp, f)).convert("RGBA"))[..., 3]
            k = int(((alfa > 12) & (d < -nevel.FADE - 8 - 3 / s)).sum())
            if k:
                lek += 1
                print(f"  MAP LEAK tile {zs}/{xs}/{f}: {k} pixels of hidden world")
    punten = 0
    for f in ("kaart.js", "vadsrijk.json"):
        t = open(os.path.join(site, "data", f), encoding="utf-8").read()
        d = json.loads(t[t.index("{"):].rstrip().rstrip(";"))

        def loop(x, pad):
            nonlocal lek, punten
            if isinstance(x, dict):
                for k, v in x.items():
                    if k in ("pos", "a", "b", "gever_pos", "plek", "coord") and isinstance(v, list) and len(v) in (2, 3) and all(isinstance(c, (int, float)) for c in v):
                        punten += 1
                        if nv.verborgen(v, n):
                            lek += 1
                            print(f"  MAP LEAK {f} {pad}: {x.get('naam') or x.get('id') or ''} at {v}")
                    else:
                        loop(v, f"{pad}.{k}" if len(pad) < 60 else pad)
            elif isinstance(x, list):
                for v in x:
                    loop(v, pad)
        loop(d, "")
    print(f"  map: {tegels} tiles + {punten} positions checked against the nevel (zones 1..{n}) -> {lek} leaks")
    return lek


def main(argv=None):
    argv = sys.argv[1:] if argv is None else argv
    if "--release" in argv:
        return release(argv)
    root = argv[0] if argv else os.path.join(os.path.dirname(__file__), "..", "..", "..", "site_build", "vadsrijk")
    d = json.load(open(os.path.join(root, "data", "vadsrijk.json"), encoding="utf-8"))
    nr = lambda z: int((re.match(r"(?:zone)?(\d+)", str(z or "")) or [0, 1])[1])  # noqa: E731
    z1, hoger = set(), {}
    for k, veld in (("zones", "naam"), ("gebieden", "naam"), ("bazen", "naam"), ("wezens", "naam"), ("items", "naam"), ("npcs", "naam"), ("quests", "titel")):
        for x in d.get(k, []):
            n = (x.get(veld) or "").strip()
            if len(n) < 5:
                continue
            zn = x["nr"] if k == "zones" else nr(x.get("zone"))
            (z1.add(n) if zn <= 1 else hoger.setdefault(n, f"{k} zone{zn}"))
    namen = {n: w for n, w in hoger.items() if n not in z1 and not any(n in a for a in z1) and n not in OOK_IN_ZONE1}
    pat = re.compile("|".join(re.escape(n) for n in sorted(namen, key=len, reverse=True)))
    lekken, leeg, n = [], [], 0
    for dp, _, fs in os.walk(root):
        for f in fs:
            if not f.endswith(".html"):
                continue
            pth = os.path.join(dp, f)
            p = Zicht()
            p.feed(open(pth, encoding="utf-8").read())
            txt = re.sub(r"\s+", " ", " ".join(p.tekst))
            rel = os.path.relpath(pth, root).replace("\\", "/")
            if rel.startswith(OVERSLAAN):
                continue
            n += 1
            gevonden = sorted(set(pat.findall(txt)))
            if gevonden:
                lekken.append((rel, gevonden[:6]))
    print(f"zone1check: {n} pages, {len(namen)} zone 2-6 names checked -> {len(lekken)} pages with a leak")
    for rel, g in sorted(lekken)[:80]:
        print("  LEAK", rel, "|", ", ".join(f"{x} ({namen[x]})" for x in g))
    return 1 if lekken else 0


if __name__ == "__main__":
    sys.exit(main())
