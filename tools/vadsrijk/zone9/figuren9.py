"""Zone 9, slice figuren: the talking figures of Het Opengeslagen Boek. Takes the approved concept models (renders-sprookjes/_bron/npc/modellen,
approved by the user, every figure), splits what has to move into bones, drops what is a particle in the game (Z's, notes, glitters, hearts),
packs the textures (every face once, 4 pixels per model pixel, 256 colours, at most 512 wide) and writes per figure
    assets/guhs/geckolib/models/entity/vr_z9_npc_<id>.geo.json
    assets/guhs/geckolib/animations/entity/vr_z9_npc_<id>.animation.json   (idle / walk / blij / praat)
    assets/guhs/textures/entity/vr_z9_npc_<id>.png
and the sizes into Z9FigurenMaten.java.
The seven Blubs share one model (vr_z9_npc_blub): every Blub has its own bone with its things and its own texture.
Run once (only when a model changes), from the project root:  python tools/vadsrijk/zone9/figuren9.py [id ...]
"""
import copy
import io
import json
import math
import os
import sys

import numpy as np
from PIL import Image

from beweging9 import animaties

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
BRON = os.path.join(ROOT, "..", "renders-sprookjes", "_bron", "npc", "modellen")
GUHS = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
JAVA = os.path.join(ROOT, "src", "main", "java", "nl", "juiced", "guhs", "feature", "vadsrijk", "zone9", "figuren", "Z9FigurenMaten.java")
D = 4   # texture pixels per model pixel

# id (npc id without z9_) -> (concept model, scale, hitbox width, hitbox height). Scale = the approved sheets (npc.png); hitbox: what stands
# indoors stays under 2 blocks, so it fits a door of two; the tall ones (VERHAAL9 13) have their real height.
FIGUREN = {
    # De Boekenlegger
    "kantlijn": ("bladzijdewachter_kantlijn", .88, 1.0, 1.95), "voetnoot": ("postguh_voetnoot", .62, .9, 1.4), "zetfout": ("drukker_zetfout", .86, 1.0, 1.95),
    "garen": ("boekbinder_garen", .86, 1.0, 1.95), "leeslamp": ("waardin_leeslamp", .86, 1.0, 1.95), "kolom": ("kwartiermeester_kolom", .9, 1.2, 1.95),
    "hoofdletter": ("bankier_hoofdletter", .9, 1.2, 1.95),
    # 01 De Toren met de Vlecht
    "vlechtje": ("vlechtje", .92, 1.1, 1.95), "optijd": ("prins_op_tijd", .9, 1.0, 1.95), "huurder": ("huurder_kopje", .62, .9, 1.2),
    # 02 Doornguhsje
    "geeuw": ("kamerheer_geeuw", .92, 1.2, 1.95), "wekker": ("de_wekker", .55, .8, 1.0), "doornguhsje": ("doornguhsje", .95, 1.8, 1.8),
    # 03 De Drie Bigguhs
    "wafel": ("bigguh_wafel", .85, 1.0, 1.95), "peperkoek": ("bigguh_peperkoek", .85, 1.0, 1.95), "kaas": ("bigguh_kaas", .85, 1.0, 1.95),
    "wolf": ("wolf_met_sjaal", 1.35, 2.2, 4.8),
    # 04 Guhbin Hood
    "guhbin": ("guhbin_hood", .9, 1.1, 1.95), "kleinejan": ("kleine_jan", 1.75, 2.4, 4.2), "tukje": ("broeder_tukje", .9, 1.1, 1.8),
    # 05 Guhcinderella
    "guhcinderella": ("guhcinderella", .9, 1.2, 1.95), "schoenlepel": ("prins_schoenlepel", .9, 1.0, 1.95), "poef": ("toverpeettante_poef", .9, 1.2, 1.95),
    "truffel": ("stiefzussen", .85, 2.0, 1.95),
    # 06 Roodguhpje (the wolf in bed 1,7 times as big as on the sheet: ronde 7)
    "roodguhpje": ("roodguhpje", .85, 1.0, 1.95), "wolfbed": ("wolf_in_bed", 1.615, 3.0, 3.2), "stamppot": ("oma_stamppot", .88, 1.0, 1.95),
    "kiek": ("jager_kiek", .9, 1.0, 1.95),
    # 07 Sneeuwguhtje
    "sneeuwguhtje": ("sneeuwguhtje", .9, 1.1, 1.95), "spiegel": ("de_te_eerlijke_spiegel", .85, 1.2, 1.95), "kijkmij": ("koningin_kijk_mij", .9, 1.2, 2.7),
    # 08 De Kikkerblub
    "kikkerblub": ("de_kikkerblub", 1.3, 1.8, 2.3), "stuiter": ("prinses_stuiter", .85, 1.2, 2.4), "hein": ("ijzeren_hein", .95, 1.3, 1.95),
    # 09 Het Lelijke Guhje
    "kwaak": ("moeder_kwaak", .95, 1.2, 1.6), "koor": ("eendjeskoor", .72, 2.0, 1.2), "reiger": ("de_oude_reiger", .85, 1.2, 3.2),
    # 10 De Kleren van de Guheizer
    "guheizer": ("de_guheizer", 1.15, 1.5, 2.6), "sleep": ("page_sleep", .8, 1.0, 1.9), "niks": ("wever_niks", .85, 1.0, 1.95),
    "noppes": ("wever_noppes", .85, 1.0, 1.9), "zegthet": ("guhtje_zegt_het", .75, .9, 1.3),
    # 11 Alice in Guhland
    "alice": ("alice", .8, .9, 1.75), "haas": ("haas_op_de_minuut", .85, 1.0, 1.95), "hoedenguh": ("de_hoedenguh", .85, 1.0, 3.2),
    "grijnsguh": ("de_grijnsguh", .85, 1.4, 1.9), "hartenguhgin": ("hartenguhgin", .95, 1.5, 2.4), "remise": ("grootmeester_remise", .9, 1.1, 1.95),
    "pietje": ("pion_pietje", .62, .7, 1.0),
    # 12 De Gelaarsde Guh
    "gelaarsd": ("de_gelaarsde_guh", .9, 1.1, 1.95), "markies": ("markies_van_kaasbas", .88, 1.2, 1.95), "grootspraak": ("reus_grootspraak", 1.75, 2.6, 4.1),
    "links": ("laarzenmaker_links", .85, 1.0, 1.8),
    # 13 Repelguhtje
    "repelguhtje": ("repelguhtje", .78, .9, 1.9), "vlasje": ("vlasje_met_spinnewiel", .85, 1.4, 1.8), "nogmeer": ("koning_nog_meer", .95, 1.2, 1.95),
}
# two models in one (per viewer: before / after the closing line)
LELIJK = ("het_lelijke_guhje", .72, "het_mooie_guhje", .9, 1.1, 1.5)
BLUBS = ("nat", "natter", "natst", "plons", "spetter", "drup", "handdoek")
BLUBMAAT = (.95, .8, 1.0)


# ------------------------------------------------------------------------------------------------------------- reading and editing the geometry
def lees(model):
    with open(os.path.join(BRON, model + ".geo.json"), encoding="utf-8") as f:
        geo = copy.deepcopy(json.load(f)["minecraft:geometry"][0])
    img = Image.open(os.path.join(BRON, model + ".png")).convert("RGBA")
    tw, th = geo["description"]["texture_width"], geo["description"]["texture_height"]
    if img.size != (tw * D, th * D):
        img = img.resize((tw * D, th * D), Image.NEAREST)
    return geo, img


def bone(geo, naam):
    return next(b for b in geo["bones"] if b["name"] == naam)


def midden(c):
    return [c["origin"][i] + c["size"][i] / 2 for i in range(3)]


def splits(geo, van, naar, keuze, pivot=None, ouder=None):
    """The cubes of bone {@code van} for which keuze(index, cube, middle) holds become a bone of their own."""
    b = bone(geo, van)
    weg = [c for i, c in enumerate(b["cubes"]) if keuze(i, c, midden(c))]
    if not weg:
        raise SystemExit(f"{geo['description']['identifier']}: nothing to split off {van} -> {naar}")
    b["cubes"] = [c for c in b["cubes"] if c not in weg]
    if pivot is None:
        m = np.array([midden(c) for c in weg])
        pivot = [float((m[:, i].min() + m[:, i].max()) / 2) for i in range(3)]
        pivot[1] = float(min(c["origin"][1] for c in weg))
    geo["bones"].insert(geo["bones"].index(b) + 1, {"name": naar, "parent": ouder or van, "pivot": [float(v) for v in pivot], "cubes": weg})


def weg(geo, naam, keuze=None):
    b = bone(geo, naam)
    n = len(b["cubes"])
    b["cubes"] = [c for i, c in enumerate(b["cubes"]) if keuze is not None and not keuze(i, c, midden(c))]
    if len(b["cubes"]) == n:
        raise SystemExit(f"{geo['description']['identifier']}: nothing to drop from {naam}")


def schaal(geo, f):
    for b in geo["bones"]:
        b["pivot"] = [v * f for v in b["pivot"]]
        for c in b.get("cubes", []):
            c["origin"] = [v * f for v in c["origin"]]
            c["size"] = [v * f for v in c["size"]]
            if "pivot" in c:
                c["pivot"] = [v * f for v in c["pivot"]]


def neus_op(geo, naam="hoofd"):
    """A mouth half behind the nose: the nose a little up, between the eyes (3,6 : 2 : 1,4 is the kit's nose)."""
    n = 0
    for c in bone(geo, naam)["cubes"]:
        x, y, z = c["size"]
        if abs(x / 3.6 - y / 2) < .02 and abs(x / 3.6 - z / 1.4) < .02 and abs(midden(c)[0]) < .6 and midden(c)[2] < -6:
            c["origin"][1] += 1.7
            n += 1
    if n != 1:
        raise SystemExit(f"{geo['description']['identifier']}: {n} noses")


class Verf:
    """A few flat colours of our own (for the sock, the knitting, the sandwich): strips under the texture."""

    def __init__(self, geo, img):
        self.geo, self.img, self.n = geo, img, 0
        self.y = img.height
        uit = Image.new("RGBA", (img.width, img.height + 16 * D), (0, 0, 0, 0))
        uit.paste(img, (0, 0))
        self.img = uit
        geo["description"]["texture_height"] = uit.height // D

    def stof(self, k, k2=None, stap=4):
        """A 16 x 16 model-pixel patch: plain with a little grain, or knitted stripes."""
        rng = np.random.default_rng(self.n + 3)
        a = np.zeros((16 * D, 16 * D, 4), np.float32)
        a[..., :3] = k
        if k2:
            a[(np.arange(16 * D) // stap) % 2 == 0, :, :3] = k2
        yy, xx = np.mgrid[0:16 * D, 0:16 * D]
        a[..., :3] *= np.where((xx + yy // 2) % 4 < 2, 1.0, .93)[..., None]
        a[..., :3] += rng.normal(0, 3, a.shape[:2] + (1,))
        a[..., 3] = 255
        u = self.n * 16
        self.img.paste(Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)), (u * D, self.y))
        self.n += 1
        return u

    def doos(self, naam, c, s, u, rot=None):
        v = self.y / D
        uv = {}
        for z, (w, h) in {"north": (s[0], s[1]), "south": (s[0], s[1]), "east": (s[2], s[1]), "west": (s[2], s[1]), "up": (s[0], s[2]), "down": (s[0], s[2])}.items():
            uv[z] = {"uv": [u + .5, v + .5], "uv_size": [max(.5, min(15, w)), max(.5, min(15, h))]}
        d = {"origin": [c[i] - s[i] / 2 for i in range(3)], "size": [float(x) for x in s], "uv": uv}
        if rot:
            d["rotation"], d["pivot"] = list(rot), list(c)
        bone(self.geo, naam)["cubes"].append(d)


def nieuw(geo, naam, ouder, pivot):
    geo["bones"].append({"name": naam, "parent": ouder, "pivot": [float(v) for v in pivot], "cubes": []})


# ------------------------------------------------------------------------------------------------------------- per figure
def bewerk(fid, geo, img):
    """What this figure needs on top of the approved model. Returns the image (some get a few colours of their own)."""
    if fid in NEUS:
        neus_op(geo)
    if fid in ("geeuw", "tukje"):
        weg(geo, "root")                                     # Z's: particles
    elif fid == "doornguhsje":
        weg(geo, "root")
    elif fid == "koor":
        weg(geo, "root", lambda i, c, m: m[1] > 22)          # notes: particles (the music stand stays)
    elif fid in ("guheizer", "sleep"):
        weg(geo, "root", lambda i, c, m: c["size"][2] < .7 and max(c["size"]) < 3.4)   # glitters of the invisible suit: particles
    elif fid == "hein":
        weg(geo, "body", lambda i, c, m: m[1] > 22 and m[2] < -7.5)  # hearts: particles
        splits(geo, "body", "banden", lambda i, c, m: (c["size"][1] == 2.2 and c["size"][0] > 15) or (c["size"] == [3.0, 3.0, 1.0] and m[2] < -9), (0, 9, 0))
    if fid == "guhcinderella":
        splits(geo, "leg_r", "muiltje", lambda i, c, m: i >= 8, (-4, 0, -8))
    elif fid == "pietje":
        splits(geo, "hoofd", "hoedje", lambda i, c, m: m[1] > 23.0 and i >= len(bone(geo, "hoofd")["cubes"]) - 9, (0, 23, 0))
    elif fid == "guheizer":
        v = Verf(geo, img)
        rood, wit = v.stof((206, 62, 84), (250, 244, 238), 6), v.stof((250, 244, 238))
        nieuw(geo, "sok", "leg_l", bone(geo, "leg_l")["pivot"])
        b = bone(geo, "leg_l")["cubes"]
        x = [c["origin"][0] for c in b] + [c["origin"][0] + c["size"][0] for c in b]
        z = [c["origin"][2] for c in b] + [c["origin"][2] + c["size"][2] for c in b]
        cx, w = (min(x) + max(x)) / 2, max(x) - min(x)
        cz, l_ = (min(z) + max(z)) / 2, max(z) - min(z)
        v.doos("sok", (cx, 1.6, cz), (w + .5, 3.0, l_ + .4), rood)
        v.doos("sok", (cx, 3.8, 0), (w + .4, 3.2, 7.6), rood)
        v.doos("sok", (cx, 5.4, 0), (w + .7, 1.2, 7.9), wit)
        return v.img
    elif fid in ("niks", "noppes"):
        v = Verf(geo, img)
        wol = v.stof((236, 150, 70) if fid == "niks" else (120, 170, 220), (250, 240, 220), 5)
        hout = v.stof((176, 126, 78))
        nieuw(geo, "brei", "body", (0, 10, -9))
        v.doos("brei", (0, 6.6, -10.4), (9, 8.4, 1.2), wol)
        v.doos("brei", (3.4, 1.6, -10.2), (2.6, 2.0, 1.0), wol)
        for q in (-1, 1):
            v.doos("brei", (q * 3.2, 11.4, -10.6), (.8, 11, .8), hout, (0, 0, q * 38))
        return v.img
    elif fid == "nogmeer":
        v = Verf(geo, img)
        brood, kaas = v.stof((226, 182, 120)), v.stof((255, 214, 90))
        nieuw(geo, "boterham", "body", (0, 8, -10))
        p = bone(geo, "stapel")["pivot"]
        x, y, z = p[0], p[1], p[2]
        m = np.array([midden(c) for c in bone(geo, "stapel")["cubes"]])
        x, z, y = float(m[:, 0].mean()), float(m[:, 2].mean()), float(min(c["origin"][1] for c in bone(geo, "stapel")["cubes"]))
        v.doos("boterham", (x, y + .7, z), (8, 1.4, 7), brood)
        v.doos("boterham", (x, y + 1.6, z), (8.6, .6, 7.6), kaas)
        v.doos("boterham", (x, y + 2.6, z), (8, 1.4, 7), brood)
        return v.img
    elif fid == "drup":
        pass
    return img


# figures whose mouth the nose covers on the approved sheet (BOUWPLAN9 10.4: "set right")
NEUS = ["vlechtje", "guhcinderella", "sneeuwguhtje", "kijkmij", "markies"]


# ------------------------------------------------------------------------------------------------------------- packing
def binnen(geo):
    """Drops the faces nobody can see: wholly inside other (unturned) boxes of the same bone (a round shape is four boxes in each other)."""
    n = tot = 0
    for b in geo["bones"]:
        dozen = [(np.array(c["origin"]), np.array(c["origin"]) + np.array(c["size"]), c) for c in b.get("cubes", []) if "rotation" not in c]
        for o, e, c in dozen:
            andere = [(a, z) for a, z, d in dozen if d is not c]
            for naam in list(c["uv"]):
                tot += 1
                as_ = {"north": 2, "south": 2, "east": 0, "west": 0, "up": 1, "down": 1}[naam]
                vast = {"north": o[2], "south": e[2], "up": e[1], "down": o[1]}.get(naam)
                if vast is None:
                    vast = (o[0], e[0])                      # (x is mirrored in some readers: hidden on both sides counts)
                ok = True
                for w in (vast if isinstance(vast, tuple) else (vast,)):
                    i, j = [k for k in range(3) if k != as_]
                    u, v = np.meshgrid(np.linspace(o[i] + 1e-3, e[i] - 1e-3, 9), np.linspace(o[j] + 1e-3, e[j] - 1e-3, 9))
                    p = np.zeros((81, 3))
                    p[:, as_], p[:, i], p[:, j] = w, u.ravel(), v.ravel()
                    dekt = np.zeros(81, bool)
                    for a, z in andere:
                        dekt |= np.all((p > a + 5e-3) & (p < z - 5e-3) | ((np.arange(3) != as_) & (p > a - 1e-6) & (p < z + 1e-6)), 1)
                    ok &= bool(dekt.all())
                if ok:
                    del c["uv"][naam]
                    n += 1
        if b.get("cubes"):
            b["cubes"] = [c for c in b["cubes"] if c["uv"]]
    return n, tot


def vlakken(geo):
    for b in geo["bones"]:
        for c in b.get("cubes", []):
            for f in c["uv"].values():
                yield f


def uitsnede(f, img):
    u, v = f["uv"]
    w, h = f["uv_size"]
    x0, x1, y0, y1 = min(u, u + w), max(u, u + w), min(v, v + h), max(v, v + h)
    d = (int(round(x0 * D)), int(round(y0 * D)), max(int(round(x0 * D)) + 1, int(round(x1 * D))), max(int(round(y0 * D)) + 1, int(round(y1 * D))))
    deel = img.crop(d)
    kl = deel.getcolors(4)
    if kl is not None and len(kl) == 1:
        deel = deel.crop((0, 0, 1, 1)).resize((2, 2))
    return deel


def legvakken(maten, maxbreed=512):
    """Shelf packing; maten = {key: (w, h)}; returns (width, height, {key: (x, y)})."""
    opp = sum((w + 2) * (h + 2) for w, h in maten.values())
    best = None
    for breed in (64, 128, 256, 384, 512, 768, 1024):
        if breed > maxbreed and best:
            break
        x = y = rij = 0
        pos, ok = {}, True
        for s in sorted(maten, key=lambda s: (-maten[s][1], -maten[s][0], str(s)[:40])):
            w, h = maten[s]
            if w + 2 > breed:
                ok = False
                break
            if x + w + 2 > breed:
                x, y, rij = 0, y + rij, 0
            pos[s] = (x + 1, y + 1)
            x += w + 2
            rij = max(rij, h + 2)
        if not ok:
            continue
        hoog = int(math.ceil((y + rij) / 16.0) * 16)
        if best is None or (best[1] > best[0] * 1.5):
            best = (breed, hoog, pos)
    return best


def plak(doel, d, px, py):
    w, h = d.size
    doel.paste(d.resize((w + 2, h + 2)), (px - 1, py - 1))   # (a bleed edge)
    doel.paste(d, (px, py))


def zet_uv(f, px, py, w, h):
    sx, sy = f["uv_size"][0] < 0, f["uv_size"][1] < 0
    u, v, du, dv = px / D, py / D, w / D, h / D
    f["uv"] = [round(u + du, 4) if sx else round(u, 4), round(v + dv, 4) if sy else round(v, 4)]
    f["uv_size"] = [round(-du if sx else du, 4), round(-dv if sy else dv, 4)]


def zacht(deel):
    """Less film grain: the concept textures have random noise per pixel, which neither shows nor packs. A small posterise keeps the drawing."""
    a = np.asarray(deel).astype(np.int32).copy()
    a[..., :3] = np.clip(((a[..., :3] + 3) // 6) * 6, 0, 255)
    return Image.fromarray(a.astype(np.uint8))


def pak_een(geo, img):
    beelden, plek = {}, []
    for f in vlakken(geo):
        d = zacht(uitsnede(f, img))
        s = (d.size, d.tobytes())
        beelden.setdefault(s, d)
        plek.append((f, s))
    namen = {s: i for i, s in enumerate(beelden)}
    b, h, pos = legvakken({namen[s]: s[0] for s in beelden})
    uit = Image.new("RGBA", (b, h), (0, 0, 0, 0))
    for s, d in beelden.items():
        plak(uit, d, *pos[namen[s]])
    for f, s in plek:
        zet_uv(f, *pos[namen[s]], *s[0])
    geo["description"]["texture_width"], geo["description"]["texture_height"] = b / D, h / D
    if b % D or h % D:
        raise SystemExit("odd texture")
    geo["description"]["texture_width"] = b // D
    geo["description"]["texture_height"] = h // D
    return uit


# ------------------------------------------------------------------------------------------------------------- writing
def schrijf(pad, tekst):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        f.write(tekst)


def schrijf_png(naam, img, kleuren=256):
    buf = io.BytesIO()
    img.quantize(kleuren, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save(buf, "PNG", optimize=True)
    p = os.path.join(GUHS, "textures", "entity", naam + ".png")
    with open(p, "wb") as f:
        f.write(buf.getvalue())
    return len(buf.getvalue())


def zyx(rot):
    """The concept renderer turns X * Y * Z, GeckoLib (bones and cubes) Z * Y * X: the same turn in GeckoLib's order."""
    x, y, z = (math.radians(v) for v in rot)
    if sum(abs(v) > 1e-6 for v in rot) < 2:
        return rot
    cx, sx, cy, sy, cz, sz = math.cos(-x), math.sin(-x), math.cos(-y), math.sin(-y), math.cos(z), math.sin(z)
    m = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    b = -math.asin(max(-1.0, min(1.0, m[2, 0])))
    if abs(math.cos(b)) > 1e-6:
        a, c = math.atan2(m[2, 1], m[2, 2]), math.atan2(m[1, 0], m[0, 0])
    else:
        a, c = math.atan2(-m[1, 2], m[1, 1]), 0.0
    return [-math.degrees(a), -math.degrees(b), math.degrees(c)]


def rond(geo, om=True):
    """The last step before writing: rotations in GeckoLib's order (once!), four decimals."""
    def r(v):
        return [round(float(x), 4) for x in v]
    for b in geo["bones"]:
        if om:
            for d in [b] + b.get("cubes", []):
                if "rotation" in d:
                    d["rotation"] = list(zyx(d["rotation"]))
        b["pivot"] = r(b["pivot"])
        if "rotation" in b:
            b["rotation"] = r(b["rotation"])
        if not b.get("cubes"):
            b.pop("cubes", None)
        for c in b.get("cubes", []):
            for k in ("origin", "size", "rotation", "pivot"):
                if k in c:
                    c[k] = r(c[k])


def schrijf_geo(naam, geo):
    rond(geo)
    geo["description"]["identifier"] = "geometry." + naam
    schrijf(os.path.join(GUHS, "geckolib", "models", "entity", naam + ".geo.json"),
            json.dumps({"format_version": "1.12.0", "minecraft:geometry": [geo]}, separators=(",", ":")) + "\n")


def schrijf_anim(naam, fid, geo):
    schrijf(os.path.join(GUHS, "geckolib", "animations", "entity", naam + ".animation.json"),
            json.dumps({"format_version": "1.8.0", "animations": animaties(fid, geo)}, separators=(",", ":")) + "\n")


def meld(naam, geo, img, n):
    print(f"{naam:26s} {img.size[0]:4d}x{img.size[1]:<4d} {n // 1024:4d} kB {sum(len(b.get('cubes', [])) for b in geo['bones']):4d} cubes "
          f"{sum(len(c['uv']) for b in geo['bones'] for c in b.get('cubes', [])):4d} faces")


def bouw(fid):
    model = FIGUREN[fid][0]
    geo, img = lees(model)
    img = bewerk(fid, geo, img)
    binnen(geo)
    uit = pak_een(geo, img)
    naam = "vr_z9_npc_" + fid
    schrijf_geo(naam, geo)
    schrijf_anim(naam, fid, geo)
    meld(naam, geo, uit, schrijf_png(naam, uit))


def bouw_lelijk():
    """Het Lelijke Guhje and Het Mooie Guhje in one model: bones l_* (before) and m_* (after the closing line), hidden per viewer."""
    g0, i0 = lees(LELIJK[0])
    g1, i1 = lees(LELIJK[2])
    schaal(g0, LELIJK[1] / LELIJK[3])
    for g, q in ((g0, "l_"), (g1, "m_")):
        for b in g["bones"]:
            b["name"] = q + b["name"]
            if "parent" in b:
                b["parent"] = q + b["parent"]
    b = max(i0.width, i1.width)
    img = Image.new("RGBA", (b, i0.height + i1.height), (0, 0, 0, 0))
    img.paste(i0, (0, 0))
    img.paste(i1, (0, i0.height))
    for f in vlakken(g1):
        f["uv"][1] += i0.height / D
    geo = g0
    geo["bones"] += g1["bones"]
    binnen(geo)
    uit = pak_een(geo, img)
    naam = "vr_z9_npc_lelijk"
    schrijf_geo(naam, geo)
    schrijf_anim(naam, "lelijk", geo)
    meld(naam, geo, uit, schrijf_png(naam, uit))


def bouw_blubs():
    """Seven Blubs, one model: what they all have (the body) once, the rest in a bone per Blub (v_<naam>, hidden for the others). The body's
    faces lie on the same place in all seven textures; every Blub's own things use the room under them."""
    alle = [lees("blub_" + n) for n in BLUBS]
    basis = []
    for c in bone(alle[0][0], "blub")["cubes"]:              # the cubes every Blub has at the same place
        if all(any(d["origin"] == c["origin"] and d["size"] == c["size"] for d in bone(g, "blub")["cubes"]) for g, _ in alle):
            basis.append((c["origin"], c["size"]))
    geo = {"description": dict(alle[0][0]["description"]), "bones": [{"name": "root", "pivot": [0, 0, 0]}, {"name": "blub", "parent": "root", "pivot": [0, 0, 0], "cubes": []}]}
    maten, beeld, plek = {}, {}, []
    for ib, (o, s) in enumerate(basis):
        cs = []
        for g, _ in alle:
            rest = [d for d in bone(g, "blub")["cubes"] if d["origin"] == o and d["size"] == s]
            cs.append(rest[0])
        c = copy.deepcopy(cs[0])
        geo["bones"][1]["cubes"].append(c)
        for z in c["uv"]:
            k = ("b", ib, z)
            delen = [zacht(uitsnede(cs[i]["uv"][z], alle[i][1])) for i in range(7)]
            w, h = max(d.width for d in delen), max(d.height for d in delen)
            delen = [d if d.size == (w, h) else d.resize((w, h), Image.NEAREST) for d in delen]
            maten[k], beeld[k] = (w, h), delen
            plek.append((c["uv"][z], k))
    bb, bh, pos = legvakken(maten, 256)
    eigen, hoogste = [], 0
    for i, n in enumerate(BLUBS):
        g, img = alle[i]
        b = {"name": "v_" + n, "parent": "blub", "pivot": [0, 0, 0], "cubes": []}
        r = {"name": "r_" + n, "parent": "root", "pivot": [0, 0, 0], "cubes": list(bone(g, "root").get("cubes", []))}
        b["cubes"] = [c for c in bone(g, "blub")["cubes"] if (c["origin"], c["size"]) not in basis]
        if n == "drup":                                      # his little rain cloud floats
            w = [c for c in b["cubes"] if midden(c)[1] > 17]
            b["cubes"] = [c for c in b["cubes"] if c not in w]
            geo["bones"].append({"name": "wolkje", "parent": "v_drup", "pivot": [2, 20, 1], "cubes": w})
        geo["bones"].append(b)
        if r["cubes"]:
            geo["bones"].append(r)
        kubus = b["cubes"] + r["cubes"] + (w if n == "drup" else [])
        m2, b2, p2 = {}, {}, []
        for c in kubus:
            for f in c["uv"].values():
                d = zacht(uitsnede(f, img))
                s = (d.size, d.tobytes())
                m2[s], b2[s] = d.size, d
                p2.append((f, s))
        nm = {s: j for j, s in enumerate(m2)}
        eb, eh, ep = legvakken({nm[s]: m2[s] for s in m2}, bb)
        x = y = rij = 0
        ep = {}
        for s in sorted(m2, key=lambda s: (-m2[s][1], -m2[s][0], s[1][:20])):
            w_, h_ = m2[s]
            if x + w_ + 2 > bb:
                x, y, rij = 0, y + rij, 0
            ep[s] = (x + 1, bh + y + 1)
            x += w_ + 2
            rij = max(rij, h_ + 2)
        hoogste = max(hoogste, bh + y + rij)
        for f, s in p2:
            zet_uv(f, *ep[s], *m2[s])
        eigen.append((b2, ep))
    hoogste = int(math.ceil(hoogste / 16) * 16)
    # (a parent has to stand before its child)
    namen = [b["name"] for b in geo["bones"]]
    if namen.index("wolkje") < namen.index("v_drup"):
        geo["bones"].append(geo["bones"].pop(namen.index("wolkje")))
    for f, k in plek:
        zet_uv(f, *pos[k], *maten[k])
    geo["description"]["texture_width"], geo["description"]["texture_height"] = bb // D, hoogste // D
    schrijf_geo("vr_z9_npc_blub", geo)
    schrijf_anim("vr_z9_npc_blub", "blub", geo)
    tot = 0
    for i, n in enumerate(BLUBS):
        img = Image.new("RGBA", (bb, hoogste), (0, 0, 0, 0))
        for k, delen in beeld.items():
            plak(img, delen[i], *pos[k])
        b2, ep = eigen[i]
        for s, d in b2.items():
            plak(img, d, *ep[s])
        tot += schrijf_png("vr_z9_npc_" + n, img)
    meld("vr_z9_npc_blub (7 textures)", geo, img, tot)
    print("   shared cubes", len(basis))


def _draai(rot):
    x, y, z = (math.radians(v) for v in rot)
    cx, sx, cy, sy, cz, sz = math.cos(-x), math.sin(-x), math.cos(-y), math.sin(-y), math.cos(z), math.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


def _om(rot, p):
    m = np.eye(4)
    m[:3, :3] = _draai(rot)
    p = np.array([-p[0], p[1], p[2]])
    m[:3, 3] = p - m[:3, :3] @ p
    return m


def top(naam, weg=()):
    """The highest point of the model in its rest pose, in units (bones in weg do not count)."""
    with open(os.path.join(GUHS, "geckolib", "models", "entity", naam + ".geo.json"), encoding="utf-8") as f:
        geo = json.load(f)["minecraft:geometry"][0]
    mats, y = {}, 0.0
    for b in geo["bones"]:
        m = _om(b.get("rotation", (0, 0, 0)), b["pivot"])
        mats[b["name"]] = mats[b["parent"]] @ m if "parent" in b else m
        if any(b["name"].startswith(w) for w in weg):
            continue
        for c in b.get("cubes", []):
            mc = mats[b["name"]] @ _om(c["rotation"], c["pivot"]) if "rotation" in c else mats[b["name"]]
            for k in range(8):
                q = [c["origin"][i] + c["size"][i] * ((k >> i) & 1) for i in range(3)]
                y = max(y, float((mc @ np.array([-q[0], q[1], q[2], 1.0]))[1]))
    return y


def java():
    r = []
    for fid, (_m, s, b, h) in FIGUREN.items():
        r.append((fid, s, b, h, top("vr_z9_npc_" + fid, ("hoedje",)) / 16 * s))
    r.append(("lelijk", LELIJK[3], LELIJK[4], LELIJK[5], top("vr_z9_npc_lelijk", ("m_",)) / 16 * LELIJK[3]))
    for n in BLUBS:
        r.append((n, BLUBMAAT[0], BLUBMAAT[1], BLUBMAAT[2], top("vr_z9_npc_blub", ("v_", "r_", "wolkje") if n != "drup" else [q + m for m in BLUBS if m != n for q in ("v_", "r_")]) / 16 * BLUBMAAT[0]))
    t = ["package nl.juiced.guhs.feature.vadsrijk.zone9.figuren;", "", "/** GENERATED by tools/vadsrijk/zone9/figuren9.py: scale, hitbox width and height, top of the model per figure (npc id without z9_). */",
         "final class Z9FigurenMaten {", "    private Z9FigurenMaten() {", "    }", "", "    static void vul() {"]
    t += [f'        Z9Figuren.soort("{f}", {s:g}f, {b:g}f, {h:g}f, {hh:.2f}f);' for f, s, b, h, hh in r]
    t += ["    }", "}", ""]
    schrijf(JAVA, "\n".join(t))


if __name__ == "__main__":
    kies = sys.argv[1:]
    for _f in FIGUREN:
        if not kies or _f in kies:
            bouw(_f)
    if not kies or "lelijk" in kies:
        bouw_lelijk()
    if not kies or "blub" in kies:
        bouw_blubs()
    java()
