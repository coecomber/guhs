"""
The map tiles of guhs.nl/vadsrijk/kaart: a clean, technical, satellite-like top-down of the real map tiles (the 64x320x64 .nbt
tiles of tools/vadsrijk/maak_kaart.py), cut into Leaflet zoom tiles. No labels in the picture: the page draws names, borders
and markers itself (sharp at every zoom, NL/EN).

    python tools/wiki_site/vadsrijk/kaart.py [--tegels <folder with t_<tx>_<tz>.nbt>] [--uit docs/wiki/vadsrijk_kaart]

Re-runnable: when the world layout moves (guhs1100-avontuur/wereldindeling), regenerate the map (maak_kaart.py) and run this
again; the page reads the bounds from kaart.json. The tiles are committed (like docs/wiki/img): CI has no Minecraft jar.

Spoilers (115-kaart): what lies behind the Grauwe nevel (the closed zones, the Keizerzone) and the basin of Het Verborgen Paradijs
is never drawn: nevel.py (the game's own GrauweNevel, read from the Java) says how deep a column lies in the playable part, the
tiles fade out over the last blocks and all-hidden tiles are not even read. Behind them lies mist.webp: a blurred grey-white
cloud over the mainland (1 px = MIST blocks). kaart.json also gets `zicht` (the visible part: the page's first view), `mist`
and `omtrek` (the outlines of zone 6, zone 7, no-man's-land and the areas of zones 6/7). Needs scipy + matplotlib (local only).
The paradise has its own tile layer (docs/wiki/vadsrijk_paradijs/kaart), which the page only loads with the spoiler step "Continent
met geheimen":    python tools/wiki_site/vadsrijk/kaart.py --paradijs    (only that layer; the default tiles stay as they are)

Leaflet frame: CRS.Simple, 1 map unit = 1 block, lat = -z, lng = x. Zoom 0 = 1 px per block (native), -1..-4 halve it; the page
zooms in to +3 with pixelated upscaling. Tile {z}/{x}/{y}.webp covers pixels [x*256, (x+1)*256) at that zoom.
"""
import argparse
import hashlib
import io
import json
import os
import re
import sys
import time
import zipfile

import numpy as np
from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
sys.path.insert(0, os.path.join(ROOT, "tools", "vadsrijk", "audit"))
sys.path.insert(0, HIER)
import tegellezer as TL  # noqa: E402
import nevel as NV  # noqa: E402

TEGELS = os.path.join(ROOT, "src", "main", "resources", "data", "guhs", "structure", "vadsrijk", "tegels")
CACHE = os.path.join(ROOT, "tools", "vadsrijk", "_cache")
MC_JAR = os.path.join(os.environ.get("APPDATA", ""), "PrismLauncher", "libraries", "com", "mojang", "minecraft", "26.1.2",
                      "minecraft-26.1.2-client.jar")
T = 256
ZOOMS = (0, -1, -2, -3, -4)
MIST = 8             # blocks per pixel of mist.webp
MAX_ZONE = 11        # (poort.MAX_ZONE: mist_<n>.webp for n = 6 .. MAX_ZONE - 1; 125-z10-wiki: + zone 10 De Holle Berg; 126-z11-wiki: + 11)
ZEERAND = 40         # water fades into the page's sea colour over this many blocks where the map tiles end
ZEE = (31, 72, 142)  # that sea colour (stijl.py: #kaart background)

DOORZICHTIG = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:barrier", "minecraft:light",
               "minecraft:structure_void", "minecraft:structure_block", "minecraft:jigsaw"}
WATER = {"minecraft:water", "minecraft:bubble_column", "minecraft:kelp", "minecraft:kelp_plant", "minecraft:seagrass",
         "minecraft:tall_seagrass"}
VAST = {"minecraft:water": (46, 98, 186), "minecraft:lava": (230, 110, 30), "minecraft:snow": (240, 244, 250),
        "minecraft:powder_snow": (236, 240, 248), "minecraft:ice": (150, 190, 240), "minecraft:packed_ice": (140, 180, 235),
        "minecraft:blue_ice": (120, 170, 235)}
GRAS = (124, 182, 84)
BLAD = (88, 150, 52)
TINT_GRAS = ("grass_block", "short_grass", "tall_grass", "fern", "large_fern", "sugar_cane", "vine")
TINT_BLAD = ("oak_leaves", "jungle_leaves", "acacia_leaves", "dark_oak_leaves", "mangrove_leaves", "birch_leaves",
             "spruce_leaves", "lily_pad", "attached_melon_stem", "melon_stem", "pumpkin_stem")


class Bronnen:
    """Textures from the mod's own assets folder, then the Minecraft client jar."""

    def __init__(self):
        self.mapen = [os.path.join(ROOT, "src", "main", "resources")]
        self.zips = []
        if os.path.exists(MC_JAR):
            z = zipfile.ZipFile(MC_JAR)
            self.zips.append((z, set(z.namelist())))
        else:
            print("  (no Minecraft jar at", MC_JAR, "- vanilla blocks get a fallback colour)")

    def lees(self, pad):
        for m in self.mapen:
            f = os.path.join(m, pad)
            if os.path.exists(f):
                return open(f, "rb").read()
        for z, namen in self.zips:
            if pad in namen:
                return z.read(pad)
        return None

    def json(self, ns, soort, p):
        d = self.lees(f"assets/{ns}/{soort}/{p}.json")
        try:
            return json.loads(d) if d else None
        except ValueError:
            return None

    def textuur(self, naam):
        ns, p = naam.split(":", 1)
        bs = self.json(ns, "blockstates", p)
        model = None
        if bs:
            if bs.get("variants"):
                v = next(iter(bs["variants"].values()))
                model = (v[0] if isinstance(v, list) else v).get("model")
            elif bs.get("multipart"):
                a = bs["multipart"][0]["apply"]
                model = (a[0] if isinstance(a, list) else a).get("model")
        gezien = {}
        for _ in range(8):
            if not model:
                break
            mns, mp = model.split(":", 1) if ":" in model else ("minecraft", model)
            m = self.json(mns, "models", mp)
            if not m:
                break
            for k, v in (m.get("textures") or {}).items():
                gezien.setdefault(k, v)
            model = m.get("parent")
        def los(t):
            for _ in range(8):
                if isinstance(t, dict):
                    t = t.get("sprite")
                if not isinstance(t, str) or not t.startswith("#"):
                    break
                t = gezien.get(t[1:])
            return t if isinstance(t, str) else None
        for k in ("top", "up", "end", "all", "texture", "cross", "plant", "wool", "particle", "side"):
            t = los(gezien.get(k))
            if t:
                return t
        return None

    def kleur(self, naam):
        t = self.textuur(naam)
        if not t:
            return None
        ns, p = t.split(":", 1) if ":" in t else ("minecraft", t)
        d = self.lees(f"assets/{ns}/textures/{p}.png")
        if not d:
            return None
        im = Image.open(io.BytesIO(d)).convert("RGBA")
        if im.height > im.width:
            im = im.crop((0, 0, im.width, im.width))
        a = np.asarray(im, np.float32)
        w = a[..., 3:4] / 255
        if w.sum() < 1:
            return None
        return tuple(float(c) for c in (a[..., :3] * w).sum((0, 1)) / w.sum())


def kleur_lut(palet, bron, cache={}):
    out = np.zeros((len(palet), 3), np.float32)
    for i, s in enumerate(palet):
        naam = s.split("[")[0]
        if naam not in cache:
            k = VAST.get(naam)
            if k is None:
                k = bron.kleur(naam)
                kort = naam.split(":")[1]
                if k is not None and naam.startswith("minecraft:"):
                    grijs = max(k) - min(k) < 18
                    if kort in TINT_GRAS and grijs:
                        k = tuple(c * g / 255 * 1.25 for c, g in zip(k, GRAS))
                    elif kort in TINT_BLAD and grijs:
                        k = tuple(c * g / 255 * 1.3 for c, g in zip(k, BLAD))
            if k is None:
                h = int(hashlib.md5(naam.encode()).hexdigest()[:6], 16)
                k = (120 + (h >> 16 & 63), 110 + (h >> 8 & 63), 110 + (h & 63))
            cache[naam] = k
        out[i] = cache[naam]
    return out


def lees_tegel(pad, bron):
    """-> (rgb 64x64x3 float, height 64x64, water depth 64x64, filled mask) for one tile (local x = column, z = row)."""
    palet, blokken = TL.lees(pad)
    if not palet or blokken is None or len(blokken[0]) == 0:
        z = np.zeros((64, 64), np.float32)
        return np.zeros((64, 64, 3), np.float32), z, z.copy(), np.zeros((64, 64), bool)
    xs, ys, zs, st = (np.asarray(a).astype(np.int64) for a in blokken)
    namen = [p.split("[")[0] for p in palet]
    vast = np.array([n not in DOORZICHTIG for n in namen])
    nat = np.array([n in WATER for n in namen])
    lut = kleur_lut(palet, bron)
    rgb = np.zeros((64, 64, 3), np.float32)
    hoog = np.zeros((64, 64), np.float32)
    diep = np.zeros((64, 64), np.float32)
    vol = np.zeros((64, 64), bool)
    k = vast[st]
    xs, ys, zs, st = xs[k], ys[k], zs[k], st[k]
    if len(xs) == 0:
        return rgb, hoog, diep, vol
    # highest block per column
    idx = zs.astype(np.int64) * 64 + xs
    orde = np.lexsort((ys, idx))
    laatste = np.r_[idx[orde][1:] != idx[orde][:-1], True]
    top = orde[laatste]
    ti = idx[top]
    rgb.reshape(-1, 3)[ti] = lut[st[top]]
    hoog.reshape(-1)[ti] = ys[top]
    vol.reshape(-1)[ti] = True
    # water: the depth to the first non-water block below the surface
    wtop = nat[st[top]]
    if wtop.any():
        bodem = ~nat[st]
        bi = idx[bodem]
        by = ys[bodem]
        o2 = np.lexsort((by, bi))
        l2 = np.r_[bi[o2][1:] != bi[o2][:-1], True]
        bod = np.full(64 * 64, -1, np.float32)
        bod[bi[o2][l2]] = by[o2][l2]
        wi = ti[wtop]
        d = hoog.reshape(-1)[wi] - bod[wi]
        diep.reshape(-1)[wi] = np.where(bod[wi] < 0, 12, np.clip(d, 0, 30))
    return rgb, hoog, diep, vol


def tegel_lijst(map_, nv):
    """The tiles the map may show at all (some column not fully behind the nevel)."""
    uit = []
    g = np.arange(0, 64 + 1, 8.0)
    for tx, tz, p in sorted(TL.tegels(map_)):
        X, Z = np.meshgrid(tx * 64 + g, tz * 64 + g)
        if nv.kaartdiepte(X, Z).max() > -NV.FADE - 8:
            uit.append((tx, tz, p))
    return uit


def sleutel(lijst):
    h = hashlib.sha1()
    for tx, tz, p in lijst:
        st = os.stat(p)
        h.update(f"{tx},{tz},{st.st_size},{int(st.st_mtime)}".encode())
    return h.hexdigest()[:16]


def bovenaanzicht(map_, nv, opnieuw=False):
    """-> (rgb uint8, height int16, water depth uint8, filled, x0, z0, the tile list)."""
    lijst = tegel_lijst(map_, nv)
    if not lijst:
        raise SystemExit(f"no tiles in {map_}")
    key = sleutel(lijst)
    os.makedirs(CACHE, exist_ok=True)
    npz = os.path.join(CACHE, f"site_kaart_{key}.npz")
    if os.path.exists(npz) and not opnieuw:
        d = np.load(npz)
        return d["rgb"], d["hoog"], d["diep"], d["vol"], int(d["x0"]), int(d["z0"]), lijst
    t0 = time.time()
    bron = Bronnen()
    txs = [t[0] for t in lijst]
    tzs = [t[1] for t in lijst]
    tx0, tz0 = min(txs), min(tzs)
    W, H = (max(txs) - tx0 + 1) * 64, (max(tzs) - tz0 + 1) * 64
    rgb = np.zeros((H, W, 3), np.uint8)
    hoog = np.zeros((H, W), np.int16)
    diep = np.zeros((H, W), np.uint8)
    vol = np.zeros((H, W), bool)
    for n, (tx, tz, p) in enumerate(lijst):
        r, h, d, v = lees_tegel(p, bron)
        j, i = (tz - tz0) * 64, (tx - tx0) * 64
        rgb[j:j + 64, i:i + 64], hoog[j:j + 64, i:i + 64], vol[j:j + 64, i:i + 64] = np.clip(r, 0, 255), h, v
        diep[j:j + 64, i:i + 64] = d
        if n % 200 == 0:
            print(f"  tiles {n}/{len(lijst)} ({time.time() - t0:.0f} s)", flush=True)
    for f in os.listdir(CACHE):
        if f.startswith("site_kaart_") and f.endswith(".npz"):
            os.remove(os.path.join(CACHE, f))
    np.savez_compressed(npz, rgb=rgb, hoog=hoog, diep=diep, vol=vol, x0=tx0 * 64, z0=tz0 * 64)
    print(f"  top-down {W}x{H} from {len(lijst)} tiles ({time.time() - t0:.0f} s)")
    return rgb, hoog, diep, vol, tx0 * 64, tz0 * 64, lijst


def kleuren(rgb, hoog, diep, vol):
    """The technical look: texture colours, soft hill shading, water by depth, a thin dark edge round every height step."""
    uit = np.zeros(rgb.shape[:2] + (4,), np.uint8)
    H = rgb.shape[0]
    for a in range(0, H, 1024):   # (in strips: the whole continent as floats is gigabytes)
        b = min(H, a + 1024)
        a1, b1 = max(0, a - 1), min(H, b + 1)
        h = hoog[a1:b1].astype(np.float32)
        gz, gx = np.gradient(h)
        sn = slice(a - a1, a - a1 + (b - a))
        gz, gx, h = gz[sn], gx[sn], h[sn]
        licht = np.clip(1 + (-gx * 0.55 - gz * 0.75) * 0.09, 0.62, 1.32)
        stap = np.maximum(np.abs(gx), np.abs(gz))
        rand = np.where(stap > 2.5, 0.86, 1.0)
        out = rgb[a:b].astype(np.float32) * (licht * rand)[..., None]
        d = diep[a:b].astype(np.float32)
        nat = d > 0
        if nat.any():
            f = np.clip(d / 14.0, 0, 1)[..., None]
            ondiep = np.array((86, 160, 214), np.float32)
            diepe = np.array((30, 72, 150), np.float32)
            out[nat] = (ondiep * (1 - f) + diepe * f)[nat]
        # a gentle lift in height: higher = a little lighter (reads as relief on a flat colour field)
        hn = np.clip((h - 60) / 220.0, -0.2, 1)
        out = out * (0.92 + 0.16 * hn[..., None])
        uit[a:b, :, :3] = np.clip(out, 0, 255)
    uit[..., 3] = np.where(vol, 255, 0)
    return uit


def dieptekaart(nv, x0, z0, W, H, stap=4):
    """nv.kaartdiepte per column (on a 4-block grid, interpolated)."""
    from scipy import ndimage
    gx, gz = np.arange(0, W + stap, stap), np.arange(0, H + stap, stap)
    G = np.zeros((len(gz), len(gx)), np.float32)
    for a in range(0, len(gz), 64):
        X, Z = np.meshgrid(x0 + gx, z0 + gz[a:a + 64])
        G[a:a + 64] = np.clip(nv.kaartdiepte(X, Z), -2000, 2000)
    # (125-z10-wiki: the Keizerrijk is a hard edge (DICHT), not a slope: a linear blend across it showed a few blocks of it where zone 10
    # borders it; every grid point next to a DICHT one counts as DICHT, so a pixel between them is hidden. Only ever hides more.)
    rond = ndimage.minimum_filter(G, size=3, mode="nearest")
    G = np.where(rond <= -1999, rond, G)
    uit = np.zeros((H, W), np.float32)
    xx = np.arange(W) / stap
    for a in range(0, H, 1024):
        zz = np.arange(a, min(H, a + 1024)) / stap
        uit[a:a + 1024] = ndimage.map_coordinates(G, np.meshgrid(zz, xx, indexing="ij"), order=1)
    return uit


def maskeer(img, diep, vol, D, x0, z0):
    """The nevel (fading out past the playable part, with a little wisp noise; the noise only ever hides MORE) and the soft end
    of the sea where the map tiles stop. Hidden pixels lose their colour too."""
    from scipy import ndimage
    # distance to the nearest column without any block (= the end of the tiles, or a hole)
    af = ndimage.distance_transform_cdt(np.pad(vol, 1), metric="chessboard")[1:-1, 1:-1]
    a = img[..., 3].astype(np.float32)
    zee = np.clip(af / ZEERAND, 0, 1)
    zee = zee * zee * (3 - 2 * zee)
    a *= np.where(diep >= 9, zee, 1)
    H = vol.shape[0]
    for k in range(0, H, 1024):
        s = slice(k, min(H, k + 1024))
        rand = (D[s] < 40) & (D[s] > -NV.FADE - 2)
        f = np.where(D[s] >= 40, 1.0, 0.0)
        if rand.any():
            zi, xi = np.nonzero(rand)
            X, Z = x0 + xi + 0.5, z0 + k + zi + 0.5
            wisp = NV.ruis2(X, Z, 70, 81) * 0.6 + NV.ruis2(X, Z, 23, 82) * 0.4
            f[zi, xi] = NV.fade(D[s][zi, xi] - 22 * wisp)
        a[s] *= f
    img[..., 3] = np.clip(a, 0, 255)
    img[img[..., 3] == 0] = 0
    return img


def mistlaag(nv, n=99):
    """mist.webp: a grey-white cloud over the mainland that lies behind the nevel (blurred: at most a hint of land).
    n (120-wiki): the map with zones 1..n open (poort.py's continent gate uses mist_<n>.webp). -> (RGBA image, [x0, z0, x1, z1])."""
    from scipy import ndimage
    bx0, bz0, bx1, bz1 = (int(v) for v in nv.doos)
    bx0 -= 128
    X, Z = np.meshgrid(np.arange(bx0, bx1, MIST) + MIST / 2, np.arange(bz0, bz1, MIST) + MIST / 2)
    d = np.zeros(X.shape)
    for k in range(0, len(X), 64):
        d[k:k + 64] = nv.kaartdiepte(X[k:k + 64], Z[k:k + 64], n)
    land = nv.land(X, Z).astype(np.float32)
    wolk = np.clip(ndimage.gaussian_filter(land, 14) * 1.35, 0, 1)                     # ~110 blocks of blur: no coast, no zones
    # the wall itself (like the game: only at the mainland, not out on the open sea)
    rand = np.exp(-np.clip(-d, 0, None) / 130.0) * np.clip(ndimage.gaussian_filter(land, 4) * 2.5 - 0.25, 0, 1)
    n1 = ndimage.gaussian_filter(NV.ruis2(X, Z, 420, 91) * 0.5 + NV.ruis2(X + Z * 0.4, Z - X * 0.4, 190, 92) * 0.35 + NV.ruis2(X - Z, Z + X, 90, 93) * 0.15, 3)
    a = np.clip(np.maximum(wolk, rand) * (0.80 + 0.30 * n1), 0, 0.97)
    # only the one big closed part: no loose pockets of mist out on the sea along the west coast
    lab, _ = ndimage.label((d < -8) & (wolk > 0.12))
    groot = lab == (np.bincount(lab.ravel())[1:].argmax() + 1)
    a *= np.clip(ndimage.gaussian_filter(ndimage.binary_dilation(groot, iterations=10).astype(np.float32), 4) * 1.8 - 0.4, 0, 1)
    a *= 1 - NV.fade(d - 40)                                                           # nothing over the clear part
    # fades out before its own frame ends
    rx = np.minimum(X - bx0, bx1 - X) / 200.0
    rz = np.minimum(Z - bz0, bz1 - Z) / 200.0
    a *= np.clip(np.minimum(rx, rz), 0, 1)
    toon = 178 + 52 * n1
    img = np.dstack([toon, toon + 3, toon + 9, a * 255])
    return np.clip(ndimage.gaussian_filter(img, (1, 1, 0)), 0, 255).astype(np.uint8), [bx0, bz0, bx1, bz1]


# ---- outlines -------------------------------------------------------------------------------------------------------------
CEL = 8


def dun(pts, tol):
    """Douglas-Peucker on a closed ring."""
    pts = np.asarray(pts, float)
    if len(pts) < 8:
        return pts
    m = len(pts) // 2

    def dp(a):
        if len(a) < 3:
            return a
        v = a[-1] - a[0]
        lengte = np.hypot(*v)
        d = np.abs(v[0] * (a[:, 1] - a[0, 1]) - v[1] * (a[:, 0] - a[0, 0])) / lengte if lengte > 1e-6 else np.hypot(*(a - a[0]).T)
        k = int(d.argmax())
        if d[k] <= tol:
            return a[[0, -1]]
        return np.vstack([dp(a[:k + 1])[:-1], dp(a[k:])])
    return np.vstack([dp(pts[:m + 1])[:-1], dp(np.vstack([pts[m:], pts[:1]]))[:-1]])


def ringen(masker, x0, z0, minimaal=60, glad=1.2):
    """The outer rings of a cell mask (CEL blocks per cell) in world blocks, largest first."""
    import contourpy
    from scipy import ndimage
    f = ndimage.gaussian_filter(np.pad(masker.astype(np.float32), 3), glad)
    uit = []
    for lijn in contourpy.contour_generator(z=f).lines(0.5):
        if len(lijn) < 8:
            continue
        p = (lijn[:-1] - 3 + 0.5) * CEL + [x0, z0]
        opp = 0.5 * abs(np.dot(p[:, 0], np.roll(p[:, 1], -1)) - np.dot(p[:, 1], np.roll(p[:, 0], -1)))
        if opp >= minimaal * CEL * CEL:
            uit.append((opp, [[int(round(a)), int(round(b))] for a, b in dun(p, 4.0)]))
    return [r for _, r in sorted(uit, key=lambda t: -t[0])]


def omtrekken(nv, root, diep, vol, D, x0, z0):
    """The real outlines on the mainland, from the land that is really there: zone 6 and 7 (their sketch outline of plan_vl.ZONES
    plus their own areas), no-man's-land (the rest of the visible mainland) and the areas of zones 6/7 (the first matching area
    of the game, cut to its zone's land). -> {id: [ring, ...]} (a ring = [[x, z], ...])."""
    from scipy import ndimage
    sys.path.insert(0, os.path.join(root, "tools"))
    sys.path.insert(0, os.path.join(root, "tools", "vadsrijk", "vasteland"))
    import plan_vl as PV
    from wiki_site.vadsrijk.bron import Bron
    bx0 = 3136
    i0 = bx0 - x0
    H = vol.shape[0] // CEL * CEL
    W = (vol.shape[1] - i0) // CEL * CEL

    def cellen(a):
        return a[:H, i0:i0 + W].reshape(H // CEL, CEL, W // CEL, CEL).mean((1, 3))
    grond = cellen((vol & (diep == 0)).astype(np.float32)) > 0.5
    grond = ndimage.binary_closing(np.pad(grond, 8), iterations=5)[8:-8, 8:-8] | grond   # rivers, canals, ponds belong to their land
    zicht = cellen(D) > 0
    X, Z = np.meshgrid(bx0 + (np.arange(W // CEL) + 0.5) * CEL, z0 + (np.arange(H // CEL) + 0.5) * CEL)
    land = grond & zicht
    gb = Bron(root).gebieden()
    ring_ids = ("z6_zijdeland", "z7_land", "z8_rijk", "z9_boek", "zone10_berg", "zone11_keizerrijk")
    keizer = nv.in_keizer(X, Z)
    zone = np.zeros(land.shape, np.int8)
    for nr in (6, 7, 8, 9, 10, 11):
        if nr <= 7:
            pol = np.array(PV.vorm(str(nr)))
            m = NV.in_veelhoek(X, Z, pol[:, 0], pol[:, 1])
        else:   # 120-wiki: zone 8 and 9 fill their own box (VadsrijkZones; their own playable part of the nevel); 125-z10-wiki: + 10
            bx = nv.zones[f"Z{nr}"]
            m = (X >= bx[0]) & (X <= bx[2] + 1) & (Z >= bx[1]) & (Z <= bx[3] + 1)
        for g in gb:
            if g["id"].startswith((f"z{nr}_", f"zone{nr}_")) and not g.get("laag") and g["id"] not in ring_ids:
                b = g["doos"]
                m |= (X >= b[0]) & (X <= b[2] + 1) & (Z >= b[1]) & (Z <= b[3] + 1)
        if nr == 10:   # (126-z11-wiki: zone 10 and 11 share the columns tx 85..90: the Keizerrijk is VastelandVorm.inKeizer)
            m &= ~keizer
        elif nr == 11:
            m &= keizer
        zone[m & land & (zone == 0)] = nr
    # the coast strips that can only belong to one zone (no slivers of no-man's-land along the sea side of zone 6 and 7)
    over = land & (zone == 0)
    zone[over & (Z > -1000) & (X < 4330)] = 6
    zone[over & (Z < -1601) & (X < 4480)] = 7
    uit = {}
    for nr, naam in ((6, "zone6"), (7, "zone7"), (8, "zone8"), (9, "zone9"), (10, "zone10"), (11, "zone11"), (0, "niemandsland")):
        m = land & (zone == nr)
        if nr == 0:
            m = ndimage.binary_opening(m, iterations=4)   # (no outline round the road strips into the nevel)
        uit[naam] = ringen(m, bx0, z0, 250)[:2]
    # areas: the first match wins, like the game
    bezet = np.zeros(land.shape, bool)
    from wiki_site.vadsrijk import onthulling
    for g in gb:
        mz = re.match(r"z([6-9])_", g["id"]) or re.match(r"zone(1[01])_", g["id"])
        nr = int(mz[1]) if mz else 0
        if not nr or g["id"] in ring_ids:
            continue
        b = g["doos"]
        if nr == 11:   # 126-z11-wiki: the round places (villages, camps, works); not the big rings, walls or what lies after hq14
            lg = g.get("laag") or {}
            if g["id"] in onthulling.Z11_GEBIED_WEG or g["id"] in onthulling.Z11_RINGGEBIED or lg.get("r_min", 0) > 0:
                continue
            vorm = (np.hypot(X - lg["cx"], Z - lg["cz"]) <= lg["r_max"]) if "r_max" in lg else (X >= b[0]) & (X <= b[2] + 1) & (Z >= b[1]) & (Z <= b[3] + 1)
        elif g.get("laag"):
            continue
        else:
            vorm = (X >= b[0]) & (X <= b[2] + 1) & (Z >= b[1]) & (Z <= b[3] + 1)
        m = vorm & land & (zone == nr) & ~bezet
        bezet |= m
        uit[g["id"]] = ringen(m, bx0, z0, 20, 0.7)[:2]
    return {k: v for k, v in uit.items() if v}


def knip(img, x0, z0, uit, kwaliteit=84, dicht=None):
    """Leaflet tiles for every zoom in ZOOMS: tile (ix, iy) at zoom z = pixels [ix*256..) of the world scaled by 2^z.
    dicht (125-z10-wiki): the hard-closed columns (the Keizerrijk, DICHT in nevel.kaartdiepte). Below zoom 0 every pixel that touches one,
    plus 4 pixels round it, is cleared: the downscale would otherwise blur open land over that edge (and the release check samples
    a coarse grid)."""
    from scipy import ndimage
    n = 0
    H, W = img.shape[:2]
    basis = Image.fromarray(img, "RGBA")
    grenzen = {}
    for z in ZOOMS:
        s = 2.0 ** z
        # world pixel bounds at this zoom (x0/z0/W/H are whole tiles of 64: whole pixels down to zoom -4)
        px0, pz0 = int(np.floor(x0 * s)), int(np.floor(z0 * s))
        bw, bh = max(1, int(round(W * s))), max(1, int(round(H * s)))
        im = basis if z == 0 else basis.resize((bw, bh), Image.LANCZOS if z < 0 else Image.NEAREST)
        if z < 0 and dicht is not None and dicht.any():
            m = np.array(Image.fromarray((dicht * 255).astype(np.uint8)).resize((bw, bh), Image.BOX)) > 0
            m = ndimage.maximum_filter(m, size=9)
            a = np.array(im.convert("RGBA"))
            a[m] = 0
            im = Image.fromarray(a, "RGBA")
        ix0, iy0 = px0 // T, pz0 // T
        ix1, iy1 = (px0 + bw - 1) // T, (pz0 + bh - 1) // T
        grenzen[z] = [ix0, iy0, ix1, iy1]
        for iy in range(iy0, iy1 + 1):
            for ix in range(ix0, ix1 + 1):
                tegel = Image.new("RGBA", (T, T), (0, 0, 0, 0))
                ox, oy = ix * T - px0, iy * T - pz0
                tegel.paste(im.crop((ox, oy, ox + T, oy + T)), (0, 0))
                if tegel.getextrema()[3][1] < 8:
                    continue
                d = os.path.join(uit, str(z), str(ix))
                os.makedirs(d, exist_ok=True)
                tegel.save(os.path.join(d, f"{iy}.webp"), "WEBP", quality=kwaliteit, method=5)
                n += 1
    return n, grenzen


def paradijslaag(map_, uit):
    """The map layer of Het Piep Paradijs (the spoiler step "Continent met geheimen"): what the map would show extra if the basin
    were open, nothing of what the default tiles show already. -> <uit>/tegels + <uit>/kaart.json (bounds, outline, middle)."""
    import shutil
    dicht, nv = NV.Nevel(ROOT, False), NV.Nevel(ROOT, True)
    m = nv.ringmaat
    r = m["RING_RO"] + 64
    lijst = [(tx, tz, p) for tx, tz, p in sorted(TL.tegels(map_))
             if abs(tx * 64 + 32 - m["RING_X"]) < r + 32 and abs(tz * 64 + 32 - m["RING_Z"]) < r * m["RING_SQ"] + 32]
    bron = Bronnen()
    tx0, tz0 = min(t[0] for t in lijst), min(t[1] for t in lijst)
    W, H = (max(t[0] for t in lijst) - tx0 + 1) * 64, (max(t[1] for t in lijst) - tz0 + 1) * 64
    x0, z0 = tx0 * 64, tz0 * 64
    rgb, hoog = np.zeros((H, W, 3), np.uint8), np.zeros((H, W), np.int16)
    diep, vol = np.zeros((H, W), np.uint8), np.zeros((H, W), bool)
    for tx, tz, p in lijst:
        a, h, d, v = lees_tegel(p, bron)
        s = (slice((tz - tz0) * 64, (tz - tz0) * 64 + 64), slice((tx - tx0) * 64, (tx - tx0) * 64 + 64))
        rgb[s], hoog[s], diep[s], vol[s] = np.clip(a, 0, 255), h, d, v
    D, Dd = dieptekaart(nv, x0, z0, W, H), dieptekaart(dicht, x0, z0, W, H)
    img = maskeer(kleuren(rgb, hoog, diep, vol), diep, vol, D, x0, z0)
    X, Z = np.meshgrid(x0 + np.arange(W) + 0.5, z0 + np.arange(H) + 0.5)
    rr, ri, _ = nv.ring(X, Z)
    img[(Dd >= 40) | (rr > m["RING_RO"] + 30)] = 0          # (the default tiles show this already / not the ring)
    if os.path.isdir(uit):
        shutil.rmtree(uit)
    os.makedirs(uit)
    n, _ = knip(img, x0, z0, os.path.join(uit, "tegels"))
    cel = (rr < ri)[:H // CEL * CEL, :W // CEL * CEL].reshape(H // CEL, CEL, W // CEL, CEL).mean((1, 3)) > 0.5
    omtrek = ringen(cel, x0, z0, 250)[:1]
    zi, xi = np.nonzero(img[..., 3] > 0)
    info = dict(x0=int(x0 + xi.min()), z0=int(z0 + zi.min()), x1=int(x0 + xi.max() + 1), z1=int(z0 + zi.max() + 1), omtrek=omtrek,
                mid=[int(m["RING_X"]), int(m["RING_Z"])], straal=int(m["RING_RO"]), tegels=n, gemaakt=time.strftime("%Y-%m-%d %H:%M"))
    with open(os.path.join(uit, "kaart.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(info, f, separators=(",", ":"))
    print(f"paradise layer -> {uit}: {n} tiles from {len(lijst)} map tiles, {info['x0']}..{info['x1']}, {info['z0']}..{info['z1']}")


def zichtvak(img, nv, x0, z0, n, stap=16):
    """The visible part of the map with zones 1..n open: the box of the opaque pixels where kaartdiepte(n) shows the world."""
    a = img[::stap, ::stap, 3] > 128
    X, Z = np.meshgrid(x0 + np.arange(a.shape[1]) * stap + 0.5, z0 + np.arange(a.shape[0]) * stap + 0.5)
    a &= (X < nv.doos[0]) | (nv.kaartdiepte(X, Z, n) > 0)
    zi, xi = np.nonzero(a.any(1))[0], np.nonzero(a.any(0))[0]
    return [int(x0 + xi[0] * stap), int(z0 + zi[0] * stap), int(x0 + (xi[-1] + 1) * stap), int(z0 + (zi[-1] + 1) * stap)]


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--tegels", default=TEGELS)
    ap.add_argument("--uit", default=os.path.join(ROOT, "docs", "wiki", "vadsrijk_kaart"))
    ap.add_argument("--opnieuw", action="store_true", help="ignore the top-down cache")
    ap.add_argument("--paradijs-open", action="store_true", help="a try-out map as if GrauweNevel.PARADIJS_OPEN were true (use another --uit)")
    ap.add_argument("--paradijs", action="store_true", help="only the extra layer of Het Piep Paradijs (docs/wiki/vadsrijk_paradijs/kaart)")
    a = ap.parse_args(argv)
    t0 = time.time()
    if a.paradijs:
        return paradijslaag(a.tegels, os.path.join(ROOT, "docs", "wiki", "vadsrijk_paradijs", "kaart"))
    if NV.controle(ROOT):
        raise SystemExit("nevel.py differs from the Java reference: compile, then nevel.py --java")
    nv = NV.Nevel(ROOT, True if a.paradijs_open else None)
    rgb, hoog, diep, vol, x0, z0, lijst = bovenaanzicht(a.tegels, nv, a.opnieuw)
    H, W = vol.shape
    D = dieptekaart(nv, x0, z0, W, H)
    img = maskeer(kleuren(rgb, hoog, diep, vol), diep, vol, D, x0, z0)
    mist, mv = mistlaag(nv)
    omtrek = omtrekken(nv, ROOT, diep, vol, D, x0, z0)
    if os.path.isdir(a.uit):
        import shutil
        shutil.rmtree(a.uit)
    os.makedirs(a.uit)
    n, grenzen = knip(img, x0, z0, os.path.join(a.uit, "tegels"), dicht=D <= -1999)
    Image.fromarray(mist, "RGBA").save(os.path.join(a.uit, "mist.webp"), "WEBP", quality=70, method=6)
    zicht_per = {}
    for nz in range(6, MAX_ZONE):   # 120-wiki: the site with only some zones of the mainland open (poort._tegels_continent)
        mn, _ = mistlaag(nv, nz)
        Image.fromarray(mn, "RGBA").save(os.path.join(a.uit, f"mist_{nz}.webp"), "WEBP", quality=70, method=6)
        zicht_per[str(nz)] = zichtvak(img, nv, x0, z0, nz)
    # the overview: sea, mist, map (1 px = 8 blocks), the whole frame
    fx0, fz0, fx1, fz1 = min(x0, mv[0]), min(z0, mv[1]), max(x0 + W, mv[2]), max(z0 + H, mv[3])
    ov = Image.new("RGBA", ((fx1 - fx0) // 8, (fz1 - fz0) // 8), ZEE + (255,))
    ov.alpha_composite(Image.fromarray(mist, "RGBA"), ((mv[0] - fx0) // 8, (mv[1] - fz0) // 8))
    klein = Image.fromarray(img, "RGBA").resize((max(1, W // 8), max(1, H // 8)), Image.LANCZOS)
    ov.alpha_composite(klein, ((x0 - fx0) // 8, (z0 - fz0) // 8))
    ov.convert("RGB").save(os.path.join(a.uit, "overzicht.webp"), "WEBP", quality=80)
    zi = np.nonzero((img[..., 3] > 128).any(1))[0]
    xi = np.nonzero((img[..., 3] > 128).any(0))[0]
    info = dict(x0=fx0, z0=fz0, x1=fx1, z1=fz1, zicht=[int(x0 + xi[0]), int(z0 + zi[0]), int(x0 + xi[-1] + 1), int(z0 + zi[-1] + 1)],
                zooms=list(ZOOMS), tegel=T, grenzen=grenzen, mist=mv, paradijs_open=bool(nv.paradijs_open),
                omtrek=omtrek, tegels=len(lijst), gemaakt=time.strftime("%Y-%m-%d %H:%M"), zicht_per=zicht_per)
    with open(os.path.join(a.uit, "kaart.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(info, f, separators=(",", ":"))
    size = sum(os.path.getsize(os.path.join(d, x)) for d, _, fs in os.walk(a.uit) for x in fs)
    print(f"map tiles -> {a.uit}: {n} tiles, {size / 1e6:.1f} MB, world x {fx0}..{fx1}, z {fz0}..{fz1}, visible {info['zicht']}, "
          f"outlines {sorted(info['omtrek'])} ({time.time() - t0:.0f} s)")


if __name__ == "__main__":
    main()
