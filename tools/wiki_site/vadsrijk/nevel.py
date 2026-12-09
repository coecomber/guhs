"""
What the world map of guhs.nl/vadsrijk may show: a faithful Python port (numpy only, also used by CI) of
feature/vadsrijk/indeling/GrauweNevel.java. Nothing is copied by hand: the playable areas (SPEELBAAR), the margins, the
PARADIJS_OPEN switch, the free zone areas (Barrieres.VRIJ), the zone boxes (VadsrijkZones) and the paradise ring
(VastelandVorm) are read from the Java sources every time, so the map follows the game.

    Nevel(root).diepte(X, Z)          = GrauweNevel.diepte: blocks inside the playable part (> 0), < 0 = in the nevel
    Nevel(root).kaartdiepte(X, Z, n)  = the same for the MAP with zones 1..n open: the island sea is always in, a part needs its
                                        zone, the tunnels never count, and the paradise ring only shows its outer rock
    python tools/wiki_site/vadsrijk/nevel.py            compare with the Java reference (nevel_java.json); exit 1 on a difference

When the nevel moves (GrauweNevel.java changes):
  1. compile the mod once (gradle compileJava), then  python tools/wiki_site/vadsrijk/nevel.py --java
     (runs NevelDump.java against build/classes: the real GrauweNevel writes nevel_java.json) and it must say "OK";
  2. python tools/wiki_site/vadsrijk/kaart.py  (the tiles, the mist and the outlines are baked with it).
The paradise: hidden on the DEFAULT map on purpose (SITE_TOONT_PARADIJS), whatever GrauweNevel.PARADIJS_OPEN says. Its own layer
(kaart.py --paradijs, docs/wiki/vadsrijk_paradijs) is only fetched with the spoiler step "Continent met geheimen" (paradijs.py).
"""
import json
import math
import os
import re
import subprocess
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
IND = os.path.join("src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "indeling")
REF = os.path.join(HIER, "nevel_java.json")
VANAF_OVERIG = 7     # a part of SPEELBAAR without a zone number in its id (no-man's-land, its roads) opens with zone 7
RING_DIK = 90        # the map shows this much of the paradise ring's outer rock at most
RING_VRIJ = 80       # ... and never closer than this to the basin's (wobbly) edge
FADE = 45            # the map fades out over this many blocks past the edge of the playable part (and FADE/3 before it)
DICHT = -1e9


def hash01(a, b, seed):
    with np.errstate(over="ignore"):
        v = (a.astype(np.int64) * 73856093) ^ (b.astype(np.int64) * 19349663) ^ np.int64(seed * 83492791)
        v = (v ^ (v >> 13)) * np.int64(1274126177)
        return ((v ^ (v >> 16)) & 0xFFFF) / 65536.0


def ruis2(X, Z, cel, seed):
    """ZeeVulling.ruis2 (smooth value noise in [0, 1))."""
    gx, gz = np.floor(X / cel), np.floor(Z / cel)
    fx, fz = X / cel - gx, Z / cel - gz
    sx, sz = fx * fx * (3 - 2 * fx), fz * fz * (3 - 2 * fz)
    return (hash01(gx, gz, seed) * (1 - sx) * (1 - sz) + hash01(gx + 1, gz, seed) * sx * (1 - sz)
            + hash01(gx, gz + 1, seed) * (1 - sx) * sz + hash01(gx + 1, gz + 1, seed) * sx * sz)


def seg_afstand(X, Z, ax, az, bx, bz):
    vx, vz = bx - ax, bz - az
    l2 = vx * vx + vz * vz
    t = 0.0 if l2 <= 0 else np.clip(((X - ax) * vx + (Z - az) * vz) / l2, 0, 1)
    return np.hypot(ax + t * vx - X, az + t * vz - Z)


def in_veelhoek(X, Z, xs, zs):
    uit = np.zeros(np.shape(X), bool)
    j = len(xs) - 1
    for i in range(len(xs)):
        if zs[i] != zs[j]:
            uit = uit ^ (((zs[i] > Z) != (zs[j] > Z)) & (X < (xs[j] - xs[i]) * (Z - zs[i]) / (zs[j] - zs[i]) + xs[i]))
        j = i
    return uit


# ---- the kinds of areas (GrauweNevel.Gebied) ---------------------------------------------------------------------------
def ellips(X, Z, cx, cz, rx, rz):
    a, b = np.abs(X - cx) / rx, np.abs(Z - cz) / rz
    return (1 - (a ** 4 + b ** 4) ** 0.25) * min(rx, rz)


def veelhoek(X, Z, xs, zs):
    best = np.full(np.shape(X), np.inf)
    j = len(xs) - 1
    for i in range(len(xs)):
        best = np.minimum(best, seg_afstand(X, Z, xs[j], zs[j], xs[i], zs[i]))
        j = i
    return np.where(in_veelhoek(X, Z, xs, zs), best, -best)


def weg(X, Z, xs, zs, half):
    best = np.full(np.shape(X), np.inf)
    for i in range(len(xs) - 1):
        best = np.minimum(best, seg_afstand(X, Z, xs[i], zs[i], xs[i + 1], zs[i + 1]))
    return half - best


def vak(X, Z, x0, z0, x1, z1):
    dx, dz = np.maximum(x0 - X, X - x1), np.maximum(z0 - Z, Z - z1)
    return np.where((dx <= 0) & (dz <= 0), -np.maximum(dx, dz), -np.hypot(np.maximum(dx, 0), np.maximum(dz, 0)))


# ---- the Java sources ---------------------------------------------------------------------------------------------------
def _java(root, naam):
    with open(os.path.join(root, IND, naam + ".java"), encoding="utf-8") as f:
        t = f.read()
    t = re.sub(r"/\*.*?\*/", "", t, flags=re.S)
    return re.sub(r"//[^\n]*", "", t)


def _getallen(s):
    return [float(x) for x in re.findall(r"-?\d+(?:\.\d+)?", s)]


def _const(t, naam):
    m = re.search(r"\b" + naam + r"\s*=\s*(-?[\d.]+)\s*[,;]", t)
    if not m:
        raise SystemExit(f"nevel.py: constant {naam} not found (did GrauweNevel/VastelandVorm change shape?)")
    return float(m[1])


def _bits(s):
    return np.array([[c == "1" for ch in r for c in format(int(ch, 16), "04b")] for r in re.findall(r'"([0-9a-fA-F]+)"', s)])


# True = the website's map and marker checks show the Piep Paradijs too (then: nevel.py, kaart.py again)
SITE_TOONT_PARADIJS = False
# 126-z11-wiki: Het Keizerrijk (zone 11) is on the map from --open-zones 11 (before that the whole of VastelandVorm.inKeizer stays DICHT),
# but never its middle: the spoiler rule (BOUWPLAN11 10) shows the land up to De Duimpoort; inside the burcht ring lie the Schaal and
# what is curled round it. A site rule only (not GrauweNevel): a hard DICHT disc round the Schaal's middle (Z11Ids.MIDDEN_X/Z).
KEIZER_VANAF = 11
SCHAAL_X, SCHAAL_Z, SCHAAL_VERBORGEN = 6380, -3640, 140


class Nevel:
    def __init__(self, root=ROOT, paradijs_open=None):
        g, v, b, z = (_java(root, n) for n in ("GrauweNevel", "VastelandVorm", "Barrieres", "VadsrijkZones"))
        self.marge = _const(g, "MARGE")
        # (user 2026-11-29: the hidden Paradise stays in the mist on the site, also while it is open in game)
        self.spel_open = re.search(r"PARADIJS_OPEN\s*=\s*(true|false)", g)[1] == "true"
        self.paradijs_open = self.spel_open and SITE_TOONT_PARADIJS if paradijs_open is None else paradijs_open
        self.doos = [_const(v, "X0"), _const(v, "Z0"), _const(v, "X1"), _const(v, "Z1")]
        self.ringmaat = {k: _const(v, k) for k in ("RING_X", "RING_Z", "RING_RI", "RING_RO", "RING_SQ", "RING_WOB",
                                                   "INDENT_ANG", "INDENT", "INDENT_W")}
        self.kx = _getallen(re.search(r"KX\s*=\s*\{([^}]*)\}", v)[1])
        self.kz = _getallen(re.search(r"KZ\s*=\s*\{([^}]*)\}", v)[1])
        self.gangen = {m[1]: (_getallen(m[2]), _getallen(m[3]), float(m[4])) for m in
                       re.finditer(r'new Gang\("(\w+)",\s*new int\[\]\s*\{([^}]*)\},\s*new int\[\]\s*\{([^}]*)\},\s*([\d.]+)', v)}
        self.vrij = {m[1]: _getallen(m[2]) for m in re.finditer(r'new Vrij\("(\w+)",([^)]*)\)', b)}
        self.zones = {m[1]: _getallen(m[2])[-4:] for m in re.finditer(r'\b([A-Z]\w*)\("\w+",\s*\w+_DX,\s*\w+_DZ,([^)]*)\)', z)}
        m = re.search(r"SPEELBAAR;\s*static\s*\{(.*?)SPEELBAAR\s*=", g, re.S)
        self.delen = [self._deel(s.strip()) for s in m[1].split(";")[1:] if s.strip()]
        self.landbits = _bits(re.search(r"\bLAND\s*=\s*\{(.*?)\}", v, re.S)[1])   # (per 16 blocks from X0/Z0)

    def _deel(self, s):
        """One l.add(...) / gang(...) line of SPEELBAAR -> (id, kind, depth function)."""
        m = re.fullmatch(r'l\.add\(zone\("(\w+)"\)\)', s)
        if m:
            cx, cz, rx, rz = self.vrij[m[1]][:4]
            return m[1], "zone", lambda X, Z: ellips(X, Z, cx, cz, rx + self.marge, rz + self.marge)
        m = re.fullmatch(r"l\.add\(vak\(VadsrijkZones\.Zone\.(\w+),\s*([\d.]+)\)\)", s)
        if m:
            x0, z0, x1, z1 = self.zones[m[1]]
            k = float(m[2])
            return m[1].lower() + "_vak", "vak", lambda X, Z: vak(X, Z, x0 - k, z0 - k, x1 + k, z1 + k)
        m = re.fullmatch(r'l\.add\(veelhoek\("(\w+)",(.*)\)\)', s, re.S)
        if m:
            xz = _getallen(m[2])
            return m[1], "veelhoek", lambda X, Z: veelhoek(X, Z, xz[0::2], xz[1::2])
        m = re.fullmatch(r'l\.add\(weg\("(\w+)",\s*([\d.]+),(.*)\)\)', s, re.S)
        if m:
            xz, half = _getallen(m[3]), float(m[2])
            return m[1], "weg", lambda X, Z: weg(X, Z, xz[0::2], xz[1::2], half)
        m = re.fullmatch(r'l\.add\(new Kom\("(\w+)"\)\)', s)
        if m:
            return m[1], "kom", self.kom
        m = re.fullmatch(r'gang\(l,\s*"(\w+)"\)', s)
        if m:
            xs, zs, half = self.gangen[m[1]]
            return "gang_" + m[1], "gang", lambda X, Z: weg(X, Z, xs, zs, half + 4)
        raise SystemExit("nevel.py: unknown part of GrauweNevel.SPEELBAAR: " + s)

    def kom(self, X, Z):
        r = self.ringmaat
        return (r["RING_RI"] + r["RING_RO"]) / 2 - np.hypot(X - r["RING_X"], (Z - r["RING_Z"]) / r["RING_SQ"])

    def diepte(self, X, Z):
        """GrauweNevel.diepte (without its early exit at > 64: compare with min(d, 64))."""
        X, Z = np.asarray(X, float), np.asarray(Z, float)
        d = np.full(X.shape, DICHT)
        for _, soort, f in self.delen:
            if soort != "kom" or self.paradijs_open:
                d = np.maximum(d, f(X, Z))
        return d

    def ring(self, X, Z):
        """VastelandVorm.ring: (rr, ri, ro)."""
        r = self.ringmaat
        X, Z = np.asarray(X, float), np.asarray(Z, float)
        dx, dz = X - r["RING_X"], (Z - r["RING_Z"]) / r["RING_SQ"]
        da = np.mod(np.arctan2(dz, dx) - r["INDENT_ANG"] + math.pi, 2 * math.pi) - math.pi
        ind = r["INDENT"] * np.exp(-da * da / (2 * r["INDENT_W"] ** 2))
        ri = r["RING_RI"] + (ruis2(X, Z, 90, 61) - 0.5) * r["RING_WOB"]
        ro = r["RING_RO"] + (ruis2(X, Z, 90, 62) - 0.5) * r["RING_WOB"] - ind
        return np.hypot(dx, dz), ri, ro

    def in_keizer(self, X, Z):
        return in_veelhoek(np.asarray(X, float), np.asarray(Z, float), self.kx, self.kz)

    def land(self, X, Z):
        """VastelandVorm's land bitmap (16-block cells)."""
        X, Z, bits = np.asarray(X, float), np.asarray(Z, float), self.landbits
        k, r = np.floor((X - self.doos[0]) / 16).astype(int), np.floor((Z - self.doos[1]) / 16).astype(int)
        ok = (k >= 0) & (r >= 0) & (k < bits.shape[1]) & (r < bits.shape[0])
        return ok & bits[np.clip(r, 0, bits.shape[0] - 1), np.clip(k, 0, bits.shape[1] - 1)]

    @staticmethod
    def vanaf(did):
        """The zone a part of SPEELBAAR opens with."""
        m = re.match(r"z(\d+)", did)
        return int(m[1]) if m else VANAF_OVERIG

    def kaartdiepte(self, X, Z, n=99):
        """How deep inside the part of the world the MAP shows (blocks, < 0 = hidden) with zones 1..n open."""
        X, Z = np.asarray(X, float), np.asarray(Z, float)
        d = self.doos[0] - X                                          # the island sea west of the mainland's box
        x0, z0, x1, z1 = self.zones["Z5"]                             # (Hoogvads' box runs on into the mainland's box)
        d = np.maximum(d, vak(X, Z, x0, z0, x1 + 24, z1))
        for did, soort, f in self.delen:
            if soort == "gang" or self.vanaf(did) > n or soort == "kom" and not self.paradijs_open:
                continue
            d = np.maximum(d, f(X, Z))
        if not self.paradijs_open:
            rr, ri, ro = self.ring(X, Z)
            grens = np.maximum(ri + RING_VRIJ, ro - RING_DIK)
            d = np.where(rr < self.ringmaat["RING_RO"] + 30, np.minimum(d, rr - grens), d)
        if n < KEIZER_VANAF:
            return np.where(self.in_keizer(X, Z), DICHT, d)
        return np.where(np.hypot(X - SCHAAL_X, Z - SCHAAL_Z) < SCHAAL_VERBORGEN, DICHT, d)

    def verborgen(self, pos, n=99):
        """Must a marker at pos ([x, y, z] or [x, z]) stay off the map? (Only on the mainland; far-away spots are instances.)"""
        x, z = float(pos[0]), float(pos[-1])
        x0, z0, x1, z1 = self.doos
        return x0 <= x < x1 and z0 <= z < z1 and bool(self.kaartdiepte(x, z, n) < 0)


def fade(d):
    """kaartdiepte -> 1 (clear) .. 0 (gone): smooth over FADE/3 blocks before and FADE blocks past the edge."""
    t = np.clip((np.asarray(d, float) + FADE) / (FADE * 4 / 3), 0, 1)
    return t * t * (3 - 2 * t)


# ---- the Java reference -------------------------------------------------------------------------------------------------
def java_dump(root=ROOT):
    """Runs NevelDump.java (the real GrauweNevel classes of build/classes) -> nevel_java.json."""
    klas = os.path.join(root, "build", "classes", "java", "main")
    if not os.path.isdir(klas):
        raise SystemExit("no build/classes: run gradle compileJava first")
    java = os.path.join(os.environ.get("APPDATA", ""), "PrismLauncher", "java", "java-25-temurin", "bin", "java.exe")
    if not os.path.exists(java):                                       # (Java 25, like the mod)
        java = "java"
    r = subprocess.run([java, "-XX:+UnlockDiagnosticVMOptions", "-XX:-BytecodeVerificationRemote", "-cp", klas, os.path.join(HIER, "NevelDump.java")],
                       capture_output=True, text=True)
    if r.returncode:
        raise SystemExit(r.stderr)
    with open(REF, "w", encoding="utf-8", newline="\n") as f:
        f.write(r.stdout.replace("\r", ""))


def controle(root=ROOT):
    with open(REF, encoding="utf-8") as f:
        ref = json.load(f)
    nv, nvo = Nevel(root, ref["paradijs_open"]), Nevel(root, True)
    p = np.array(ref["punten"], float)
    X, Z = p[:, 0], p[:, 1]
    fout = []
    if Nevel(root).spel_open != ref["paradijs_open"]:   # (120-wiki: the game's flag; paradijs_open is the site's, see SITE_TOONT_PARADIJS)
        fout.append("PARADIJS_OPEN differs from the reference: run with --java")
    for i, (naam, d) in enumerate((("diepte", nv.diepte(X, Z)), ("diepte (paradise open)", nvo.diepte(X, Z)))):
        j = p[:, 2 + i]
        e = np.abs(np.minimum(d, 64) - np.minimum(j, 64))
        e = np.where((d < -1e8) & (j < -1e8), 0, e)
        e = np.where((d > 64) & (j > 64), 0, e)
        print(f"  {naam}: {len(p)} points, max difference {e.max():.4f}")
        if e.max() > 0.01:
            k = int(e.argmax())
            fout.append(f"{naam} at {X[k]}, {Z[k]}: python {d[k]:.3f}, java {j[k]:.3f}")
    e = np.abs(np.stack(nv.ring(X, Z), 1) - p[:, 4:7]).max()
    print(f"  ring: max difference {e:.4f}")
    if e > 0.01:
        fout.append("ring differs")
    if (nv.in_keizer(X, Z) != (p[:, 7] > 0)).any():
        fout.append("inKeizer differs")
    for x in fout:
        print("  WRONG:", x)
    print("nevel.py = GrauweNevel.java:", "OK" if not fout else "NOT the same")
    return 1 if fout else 0


if __name__ == "__main__":
    if "--java" in sys.argv:
        java_dump()
    sys.exit(controle())
