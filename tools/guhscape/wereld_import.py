"""Guhscape golf 4 (agent lader): imports a world package of the world builder into the mod.

    python tools/guhscape/wereld_import.py [BRON] [--doel DIR] [--droog] [--verslag FILE]

BRON (default: the test area) = a folder as in "Guhscape map/AANLEVERSPEC.md": manifest.json, plekken.csv, gebieden.csv and the
pieces stuk_<i>_<j>[_<k>].nbt (in the folder itself or in stukken/). The script
  1. checks the manifest (X_START, Z_START, stukmaat, y_basis) and every piece (gzip NBT, size, DataVersion, block ids: vanilla
     against the 26.1.2 client jar, guhs: against our blockstates; no entities; blocks with block-entity data are listed),
  2. checks plekken.csv: known kinds, the plek inside a piece (cell + layer), what the piece holds there (ground at y, room for
     the feet at y + 1, a log for a tree), monster/baas ids against GuhScape_modellen/gevechtsdata.json, npc ids known in the code,
     the arena of a baas, the target of ingang/uitgang/klimmen/boot;
  3. checks gebieden.csv (numbers, parents);
  4. copies everything flat into src/main/resources/data/guhs/structure/guhscape/wereld/ (old pieces there are removed first),
  5. writes a short report (default tools/guhscape/wereld_import_verslag.md) and prints it.
The world builder's folder is only read, never changed. --droog: check only, copy nothing.
"""
import argparse
import csv
import glob
import gzip
import io
import json
import os
import re
import shutil
import struct
import sys
import zipfile
from collections import Counter, defaultdict

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
STANDAARD_BRON = r"C:\Users\Juiced\Documents\GuhScape boss models\Guhscape map\06_wereld_v4\testgebied"
GEVECHTSDATA = r"C:\Users\Juiced\Documents\GuhScape boss models\GuhScape_modellen\gevechtsdata.json"
DOEL = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "guhscape", "wereld")
JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "guhscape")
BLOCKSTATES = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs", "blockstates")
DATA_VERSION = 4790
SOORTEN = {"respawn", "npc", "boom", "rots", "visplek", "station", "altaar", "kraam", "kist", "moestuin", "parcours", "bank", "winkel",
           "monster", "baas", "ingang", "uitgang", "klimmen", "boot", "anker", "jaagveld", "jaagplek"}
CODE_DOELEN = {"riool"}
STAM = {"minecraft:oak_log": "boom", "minecraft:dark_oak_log": "eik", "minecraft:jungle_log": "wilg"}
ROTSEN = {"koper", "tin", "klei", "krabbel", "krabbelsteen", "ijzer", "zilver", "kool", "kolen", "steenkool", "goud", "edelsteen"}
STATIONS = {"oven", "aambeeld", "pottenwiel", "pottenbakkerswiel", "wiel", "pottenoven", "waterbron", "waterton", "beitel", "fornuis"}


# ---------------------------------------------------------------------------------------------------------------------------
# NBT (read only)
# ---------------------------------------------------------------------------------------------------------------------------
class Lezer:
    def __init__(self, data):
        self.b = io.BytesIO(data)

    def lees(self, n):
        return self.b.read(n)

    def tag(self, t):
        if t == 1:
            return struct.unpack(">b", self.lees(1))[0]
        if t == 2:
            return struct.unpack(">h", self.lees(2))[0]
        if t == 3:
            return struct.unpack(">i", self.lees(4))[0]
        if t == 4:
            return struct.unpack(">q", self.lees(8))[0]
        if t == 5:
            return struct.unpack(">f", self.lees(4))[0]
        if t == 6:
            return struct.unpack(">d", self.lees(8))[0]
        if t == 7:
            n = struct.unpack(">i", self.lees(4))[0]
            return self.lees(n)
        if t == 8:
            n = struct.unpack(">H", self.lees(2))[0]
            return self.lees(n).decode("utf-8", "replace")
        if t == 9:
            st = self.lees(1)[0]
            n = struct.unpack(">i", self.lees(4))[0]
            return [self.tag(st) for _ in range(n)]
        if t == 10:
            d = {}
            while True:
                st = self.lees(1)[0]
                if st == 0:
                    return d
                n = struct.unpack(">H", self.lees(2))[0]
                naam = self.lees(n).decode("utf-8", "replace")
                d[naam] = self.tag(st)
        if t == 11:
            n = struct.unpack(">i", self.lees(4))[0]
            return list(struct.unpack(">%di" % n, self.lees(4 * n)))
        if t == 12:
            n = struct.unpack(">i", self.lees(4))[0]
            return list(struct.unpack(">%dq" % n, self.lees(8 * n)))
        raise ValueError("onbekende NBT-tag %d" % t)


def lees_nbt(pad):
    data = gzip.open(pad).read()
    r = Lezer(data)
    t = r.lees(1)[0]
    n = struct.unpack(">H", r.lees(2))[0]
    r.lees(n)
    return r.tag(t)


# ---------------------------------------------------------------------------------------------------------------------------
# what is known
# ---------------------------------------------------------------------------------------------------------------------------
def vanilla_blokken():
    kand = glob.glob(os.path.expanduser("~/.gradle/caches/neoformruntime/artifacts/minecraft_26.1.2_client.jar"))
    if not kand:
        return None
    with zipfile.ZipFile(kand[0]) as z:
        return {"minecraft:" + os.path.basename(n)[:-5] for n in z.namelist() if n.startswith("assets/minecraft/blockstates/") and n.endswith(".json")}


def guhs_blokken():
    return {"guhs:" + os.path.basename(p)[:-5] for p in glob.glob(os.path.join(BLOCKSTATES, "*.json"))}


def gevecht_ids():
    try:
        with open(GEVECHTSDATA, encoding="utf-8") as f:
            d = json.load(f)
        return {k for k in d if not k.startswith("_")}
    except (OSError, ValueError):
        return None


_JAVA_TEKST = None


def in_code(tekst):
    global _JAVA_TEKST
    if _JAVA_TEKST is None:
        delen = []
        for p in glob.glob(os.path.join(JAVA, "**", "*.java"), recursive=True):
            with open(p, encoding="utf-8") as f:
                delen.append(f.read())
        _JAVA_TEKST = "\n".join(delen)
    return ('"%s"' % tekst) in _JAVA_TEKST


# ---------------------------------------------------------------------------------------------------------------------------
# the check
# ---------------------------------------------------------------------------------------------------------------------------
STUK_RE = re.compile(r"stuk_(-?\d+)_(-?\d+)(?:_(-?\d+))?\.nbt$")


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("bron", nargs="?", default=STANDAARD_BRON)
    ap.add_argument("--doel", default=DOEL)
    ap.add_argument("--droog", action="store_true")
    ap.add_argument("--verslag", default=os.path.join(ROOT, "tools", "guhscape", "wereld_import_verslag.md"))
    a = ap.parse_args()
    fouten, let_op, info = [], [], []

    # 1. manifest
    with open(os.path.join(a.bron, "manifest.json"), encoding="utf-8") as f:
        m = json.load(f)
    xs, zs = m.get("X_START", 0), m.get("Z_START", 0)
    maat = m.get("stukmaat", [50, 44, 50])
    if isinstance(maat, int):
        maat = [maat, 44, maat]
    yb = {int(k): v for k, v in (m.get("y_basis") or {"0": 57}).items()} if isinstance(m.get("y_basis"), dict) else {0: m.get("y_basis", 57)}
    for sleutel in ("X_START", "Z_START", "stukmaat", "y_basis"):
        if sleutel not in m:
            let_op.append("manifest: '%s' ontbreekt (standaard gebruikt)" % sleutel)
    if maat != [50, 44, 50]:
        let_op.append("manifest: stukmaat %s (verwacht 50x44x50)" % maat)
    if yb.get(0, 57) != 57:
        let_op.append("manifest: y-basis van laag 0 is %s (verwacht 57)" % yb.get(0))
    info.append("manifest: X_START %s, Z_START %s, stukmaat %s, y_basis %s, wereldversie %s" % (xs, zs, maat, yb, m.get("wereldversie", 1)))

    # 2. the pieces
    bestanden = sorted(set(glob.glob(os.path.join(a.bron, "stuk_*.nbt")) + glob.glob(os.path.join(a.bron, "stukken", "stuk_*.nbt"))))
    stukken = {}
    for p in bestanden:
        mt = STUK_RE.search(os.path.basename(p))
        if not mt:
            let_op.append("vreemde bestandsnaam: %s" % os.path.basename(p))
            continue
        stukken[(int(mt.group(1)), int(mt.group(2)), int(mt.group(3) or 0))] = p
    in_manifest = {(s["i"], s["j"], s.get("k", 0)) for s in m.get("stukken", []) if isinstance(s, dict)}
    if in_manifest and in_manifest != set(stukken):
        let_op.append("manifest noemt %d stukken, map heeft er %d (verschil: %s)" % (len(in_manifest), len(stukken), sorted(in_manifest ^ set(stukken))[:8]))
    vanilla, guhs = vanilla_blokken(), guhs_blokken()
    if vanilla is None:
        let_op.append("minecraft-jar niet gevonden: vanilla blok-id's niet gecontroleerd")
    onbekend, met_be, entiteiten = Counter(), Counter(), 0
    groottes = Counter()
    for (i, j, k), p in sorted(stukken.items()):
        try:
            t = lees_nbt(p)
        except Exception as e:  # noqa: BLE001
            fouten.append("%s: geen geldige NBT (%s)" % (os.path.basename(p), e))
            continue
        if t.get("size") != maat:
            fouten.append("%s: maat %s (verwacht %s)" % (os.path.basename(p), t.get("size"), maat))
        if t.get("DataVersion") != DATA_VERSION:
            let_op.append("%s: DataVersion %s (mod: %d)" % (os.path.basename(p), t.get("DataVersion"), DATA_VERSION))
        if t.get("entities"):
            entiteiten += len(t["entities"])
        palet = t.get("palette") or (t.get("palettes") or [[]])[0]
        namen = [e.get("Name", "?") for e in palet]
        for n in set(namen):
            if n.startswith("minecraft:") and vanilla is not None and n not in vanilla:
                onbekend[n] += 1
            elif n.startswith("guhs:") and n not in guhs:
                onbekend[n] += 1
            elif not n.startswith(("minecraft:", "guhs:")):
                onbekend[n] += 1
        for b in t.get("blocks", []):
            if "nbt" in b:
                met_be[namen[b["state"]]] += 1
        groottes[k] += os.path.getsize(p)
    if onbekend:
        fouten.append("onbekende blokken: %s" % dict(onbekend))
    if entiteiten:
        fouten.append("%d entities in de stukken (de code zet wezens neer; haal ze eruit)" % entiteiten)
    if met_be:
        let_op.append("blokken met eigen data (block entities): %s" % dict(met_be))
    cellen = defaultdict(set)
    for (i, j, k) in stukken:
        cellen[(i, j)].add(k)
    info.append("%d stukken in %d cellen (lagen %s), %.1f MB als .nbt (%s)" % (len(stukken), len(cellen), sorted({k for (_, _, k) in stukken}),
                sum(groottes.values()) / 1e6, ", ".join("k %d: %.1f MB" % (k, v / 1e6) for k, v in sorted(groottes.items()))))

    # a lookup of the blocks around the plekken (air is not in the pieces: a missing block = air)
    rooster = {}

    def blok(x, y, z):
        i, j = (x - xs) // maat[0], (z - zs) // maat[2]
        for k, yy in sorted(yb.items()):
            if yy <= y < yy + maat[1] and (i, j, k) in stukken:
                sleutel = (i, j, k)
                if sleutel not in rooster:
                    if len(rooster) > 6:
                        rooster.clear()   # (the plekken are sorted by cell: a few pieces in memory at a time)
                    t = lees_nbt(stukken[sleutel])
                    namen = [e.get("Name", "?") for e in (t.get("palette") or (t.get("palettes") or [[]])[0])]
                    rooster[sleutel] = {tuple(b["pos"]): namen[b["state"]] for b in t.get("blocks", [])}
                return rooster[sleutel].get((x - xs - i * maat[0], y - yy, z - zs - j * maat[2]), "minecraft:air")
        return None

    def vast(n):
        return n not in (None, "minecraft:air", "minecraft:water", "minecraft:short_grass", "minecraft:tall_grass") and not any(
            w in n for w in ("flower", "petals", "carpet", "torch", "sapling", "button", "pressure_plate", "rail", "fern", "dandelion", "poppy", "door",
                             "_sign", "banner", "lantern", "tulip", "orchid", "allium", "bluet", "daisy", "cornflower", "lily_of"))

    # 3. plekken.csv
    plekken = []
    with open(os.path.join(a.bron, "plekken.csv"), encoding="utf-8-sig", newline="") as f:
        for nr, rij in enumerate(csv.reader(f), 1):
            if not rij or rij[0].strip().startswith("#") or rij[0].strip().lower() == "soort":
                continue
            if len(rij) < 5:
                fouten.append("plekken.csv regel %d: te weinig kolommen" % nr)
                continue
            try:
                plekken.append((nr, rij[0].strip().lower(), rij[1].strip(), int(rij[2]), int(rij[3]), int(rij[4]), ",".join(rij[5:]).strip()))
            except ValueError:
                fouten.append("plekken.csv regel %d: geen getal in x/y/z" % nr)
    gevecht = gevecht_ids()
    ids = Counter(p[2] for p in plekken)
    soorten = Counter(p[1] for p in plekken)
    info.append("plekken.csv: %d plekken %s" % (len(plekken), dict(soorten)))
    boomsoort = Counter()
    for nr, soort, pid, x, y, z, extra in sorted(plekken, key=lambda q: ((q[3] - xs) // maat[0], (q[5] - zs) // maat[2], q[0])):
        waar = "regel %d (%s,%s @ %d,%d,%d)" % (nr, soort, pid, x, y, z)
        if soort not in SOORTEN:
            let_op.append("%s: onbekende soort" % waar)
        i, j = (x - xs) // maat[0], (z - zs) // maat[2]
        if (i, j) not in cellen:
            fouten.append("%s: ligt niet in een stuk (cel %d,%d is zee)" % (waar, i, j))
            continue
        grond, voet, boven = blok(x, y, z), blok(x, y + 1, z), blok(x, y + 2, z)
        if grond is None:
            fouten.append("%s: geen laag voor y %d in cel %d,%d" % (waar, y, i, j))
            continue
        if soort == "boom":
            stam = voet if voet in STAM else (grond if grond in STAM else None)
            if stam is None:
                let_op.append("%s: geen stam op y+1 (%s); de code zet daar een eigen boom" % (waar, voet))
            else:
                boomsoort[(pid, STAM[stam])] += 1
            continue
        if not vast(grond):
            let_op.append("%s: y is geen grond (%s)" % (waar, grond))
        if soort in ("npc", "respawn", "monster", "baas", "ingang", "uitgang", "klimmen", "boot", "bank", "winkel") and vast(voet):
            let_op.append("%s: de voeten (y+1) zitten in %s" % (waar, voet))
        if soort in ("rots", "station", "altaar") and voet not in ("minecraft:air", None):
            let_op.append("%s: op y+1 staat al %s (de code zet het object daar)" % (waar, voet))
        if soort == "rots" and pid not in ROTSEN:
            let_op.append("%s: onbekende rots" % waar)
        if soort == "station" and pid not in STATIONS:
            let_op.append("%s: station zonder code" % waar)
        if soort in ("monster", "baas") and gevecht is not None and pid not in gevecht and not set(pid.split("/")) & gevecht:
            let_op.append("%s: id niet in gevechtsdata.json" % waar)
        if soort == "baas":
            d = extra.split(";")
            if len(d) != 4 or not all(re.fullmatch(r"-?\d+", s.strip()) for s in d):
                fouten.append("%s: arena moet x1;z1;x2;z2 zijn (is '%s')" % (waar, extra))
            else:
                x1, z1, x2, z2 = (int(s) for s in d)
                if not (min(x1, x2) <= x <= max(x1, x2) and min(z1, z2) <= z <= max(z1, z2)):
                    let_op.append("%s: de baas staat buiten zijn arena" % waar)
        if soort == "monster" and extra and not re.fullmatch(r"\d+;\d+", extra):
            let_op.append("%s: extra moet aantal;straal zijn (is '%s')" % (waar, extra))
        if soort == "npc" and not in_code(pid):
            let_op.append("%s: npc-id onbekend in de code (wordt niet neergezet)" % waar)
        if soort == "npc" and ids[pid] > 1:
            let_op.append("%s: npc-id komt %dx voor (alleen de eerste telt)" % (waar, ids[pid]))
        if soort in ("ingang", "uitgang", "klimmen", "boot"):
            doel = re.split(r"[;\s(]", extra, maxsplit=1)[0].strip() if extra else pid
            if doel[:1].isdigit():
                doel = ""
            wegen = [q for q in plekken if q[1] in ("ingang", "uitgang", "klimmen", "boot") and q[0] != nr]
            gevonden = (doel in CODE_DOELEN or any(q[2] == doel for q in wegen) or any(q[6].split(";")[0].split(" ")[0] == pid for q in wegen)
                        or any(doel and doel in q[2] and q[1] == soort for q in wegen)
                        or any(len(w) >= 4 and w in q[2] and q[1] == soort for w in doel.split("_") for q in wegen))
            if not gevonden and re.search(r"\d+\s*guhlden", extra):
                info.append("%s: poort met tol (%s)" % (waar, extra))
            elif not gevonden and soort != "uitgang":
                let_op.append("%s: doel '%s' bestaat niet: de weg blijft dicht" % (waar, extra or pid))
    if boomsoort:
        info.append("bomen (csv-id, stamsoort): %s; de stamsoort beslist (eiken stam = boom, donkere eik = eik lv 15, jungle = wilg lv 30)"
                    % dict(sorted(boomsoort.items())))

    # 4. gebieden.csv
    gebieden = []
    pg = os.path.join(a.bron, "gebieden.csv")
    if os.path.exists(pg):
        with open(pg, encoding="utf-8-sig", newline="") as f:
            for nr, rij in enumerate(csv.reader(f), 1):
                if not rij or rij[0].strip().lower() == "naam" or rij[0].strip().startswith("#"):
                    continue
                try:
                    gebieden.append((rij[0].strip(), int(rij[1]), int(rij[2]), int(rij[3]), int(rij[4]), rij[5].strip() if len(rij) > 5 else ""))
                except (ValueError, IndexError):
                    fouten.append("gebieden.csv regel %d: onleesbaar" % nr)
        namen = {g[0] for g in gebieden}
        for g in gebieden:
            if g[5] and g[5] not in namen:
                let_op.append("gebied %s: ouder '%s' bestaat niet" % (g[0], g[5]))
        info.append("gebieden.csv: %d gebieden (%d zonder ouder)" % (len(gebieden), sum(1 for g in gebieden if not g[5])))
    else:
        let_op.append("geen gebieden.csv: de oude gebieden blijven")

    # 5. copy
    if not a.droog and not fouten:
        os.makedirs(a.doel, exist_ok=True)
        for p in glob.glob(os.path.join(a.doel, "*")):
            if p.endswith((".nbt", ".csv", ".json")):
                os.remove(p)
        for (i, j, k), p in stukken.items():
            shutil.copyfile(p, os.path.join(a.doel, os.path.basename(p)))
        for n in ("manifest.json", "plekken.csv", "gebieden.csv"):
            if os.path.exists(os.path.join(a.bron, n)):
                shutil.copyfile(os.path.join(a.bron, n), os.path.join(a.doel, n))
        info.append("gekopieerd naar %s" % os.path.relpath(a.doel, ROOT).replace(os.sep, "/"))
    elif fouten:
        info.append("NIET gekopieerd: eerst de fouten oplossen")

    regels = ["# Wereld-import: %s" % os.path.basename(os.path.normpath(a.bron)), "", "Bron: `%s`" % a.bron, ""]
    regels += ["## Wat er is"] + ["- " + s for s in info] + [""]
    regels += ["## Fouten (%d)" % len(fouten)] + (["- " + s for s in fouten] or ["- geen"]) + [""]
    regels += ["## Let op (%d)" % len(let_op)] + (["- " + s for s in let_op] or ["- niets"]) + [""]
    tekst = "\n".join(regels)
    with open(a.verslag, "w", encoding="utf-8", newline="\n") as f:
        f.write(tekst)
    print(tekst)
    return 1 if fouten else 0


if __name__ == "__main__":
    sys.exit(main())
