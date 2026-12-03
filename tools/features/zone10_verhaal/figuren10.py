"""Zone 10, slice verhaal: the talking people of De Holle Berg that are not a plain guh (VERHAAL10 13; looks: renders-holleberg/wezens/
blad5_npcs.png, Drukduim C from kies_drukduim.png). Takes the approved concept models (renders-holleberg/_bron/wezens/modellen), packs their
textures (every face once, 4 pixels per model pixel, 256 colours), turns multi-axis rotations once from the concept renderer's X*Y*Z to
GeckoLib's Z*Y*X (tools/vadsrijk/geckodraai.py) and writes per figure
    assets/guhs/geckolib/models/entity/vr_zone10_npc_<id>.geo.json
    assets/guhs/geckolib/animations/entity/vr_zone10_npc_<id>.animation.json   (idle / walk / zit / blij, only bones the model has)
    assets/guhs/textures/entity/vr_zone10_npc_<id>.png
Run once (only when a model changes), from the project root:  python tools/features/zone10_verhaal/figuren10.py [map met modellen]
Java: zone10/verhaal/Z10Figuren.SOORTEN has the size of each; Z10Npcs says which NPC wears which figure.
"""
import copy
import io
import json
import math
import os
import sys

from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HIER, "..", "..", "vadsrijk"))
import geckodraai  # noqa: E402  (concept models turn X*Y*Z, GeckoLib Z*Y*X: once, in bouw())

ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
BRON = os.path.join(ROOT, "..", "renders-holleberg", "_bron", "wezens", "modellen")
GUHS = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
SCHAAL = 4   # texture pixels per model pixel

# figure id -> concept model (Java: Z10Figuren.SOORTEN has the size of each)
FIGUREN = {
    "verzetsleider": "npc10_verzetsleider", "smokkelaar": "npc10_smokkelaar", "oudste": "npc10_opa_gruis", "smid": "npc10_smid",
    "opzichter": "npc10_mika_opzichter", "boorploeg": "npc10_mika_boorploeg", "vluchteling": "npc10_vluchteling", "kind": "npc10_vluchtelingkind",
    "steenwacht": "npc10_steenwacht", "mijnwerker0": "npc10_mijnwerker0", "mijnwerker1": "npc10_mijnwerker1", "verzet0": "npc10_verzetslid0",
    "verzet1": "npc10_verzetslid1", "visser0": "npc10_glimvisser0", "visser1": "npc10_glimvisser1", "drukduim": "drukduim_c_blij",
    "persknecht": "persknecht_blij", "echootje": "echootje_blij", "salamandertje": "pet_salamandertje", "kristalreus": "kristalreus_blij",
}


def vul(geo, img):
    """Packs the faces: returns the new geometry and image. Face rects are in model pixels (256 wide)."""
    beelden, plek = {}, []
    for b in geo["bones"]:
        for c in b.get("cubes", []):
            for naam, f in c["uv"].items():
                u, v = f["uv"]
                w, h = f["uv_size"]
                x0, x1, y0, y1 = min(u, u + w), max(u, u + w), min(v, v + h), max(v, v + h)
                doos = (int(round(x0 * SCHAAL)), int(round(y0 * SCHAAL)), max(int(round(x0 * SCHAAL)) + 1, int(round(x1 * SCHAAL))),
                        max(int(round(y0 * SCHAAL)) + 1, int(round(y1 * SCHAAL))))
                deel = img.crop(doos)
                kleuren = deel.getcolors(4)
                if kleuren is not None and len(kleuren) == 1:
                    deel = deel.crop((0, 0, 1, 1)).resize((2, 2))   # one colour: a speck is enough
                sleutel = (deel.size, deel.tobytes())
                beelden.setdefault(sleutel, deel)
                plek.append((f, sleutel, w < 0, h < 0))
    breed = 256
    while True:
        rijen = sorted(beelden, key=lambda s: (-s[0][1], -s[0][0]))
        x = y = rij = 0
        pos, ok = {}, True
        for s in rijen:
            w, h = s[0]
            if w + 2 > breed:
                ok = False
                break
            if x + w + 2 > breed:
                x, y, rij = 0, y + rij, 0
            pos[s] = (x + 1, y + 1)
            x += w + 2
            rij = max(rij, h + 2)
        hoog = y + rij
        if ok and hoog <= breed * 2:
            break
        breed *= 2
    hoog = int(math.ceil(hoog / 16.0) * 16)
    uit = Image.new("RGBA", (breed, hoog), (0, 0, 0, 0))
    for s, (px, py) in pos.items():
        d = beelden[s]
        w, h = d.size
        uit.paste(d.resize((w + 2, h + 2)), (px - 1, py - 1))   # (a bleed edge)
        uit.paste(d, (px, py))
    for f, s, sx, sy in plek:
        px, py = pos[s]
        w, h = s[0]
        u, v, du, dv = px / SCHAAL, py / SCHAAL, w / SCHAAL, h / SCHAAL
        f["uv"] = [round(u + du, 4) if sx else round(u, 4), round(v + dv, 4) if sy else round(v, 4)]
        f["uv_size"] = [round(-du if sx else du, 4), round(-dv if sy else dv, 4)]
    geo["description"]["texture_width"] = breed // SCHAAL
    geo["description"]["texture_height"] = hoog // SCHAAL
    return geo, uit


KAPKLEUR = [(34, 32, 40), (236, 234, 230), (20, 18, 24)]


def vizier(geo):
    """Sergeant Streng before the reveal: his visor is down (nothing of a face to see)."""
    k = [b for b in geo["bones"] if b["name"] == "hoofd"][0]
    g = max(k["cubes"], key=lambda c: c["size"][0] * c["size"][1])
    _x, y, _z = g["origin"]
    _w, h, _l = g["size"]
    z0 = min(c["origin"][2] for c in k["cubes"]) - .7
    r = 14.0   # (half the width: past the cheeks)
    b = 2 * r / 7.0
    uit = [((-r + i * b, y - .2, z0), (b, h + .2, .9), 0 if i % 2 == 0 else 1) for i in range(7)]
    for x1 in (-r, r - .9):   # cheek plates: from the side there is no face to see either
        uit += [((x1, y - .2, z0 + .9 + i * 4.2), (.9, h + .2, 4.2), 1 if i % 2 == 0 else 0) for i in range(3)]
    return uit + [((-r + 1.5, y + h * .55, z0 - .25), (2 * r - 3, 1.1, .4), 2)]


def bouw(fid, model):
    with open(os.path.join(BRON, model + ".geo.json"), encoding="utf-8") as f:
        d = json.load(f)
    geo = copy.deepcopy(d["minecraft:geometry"][0])
    img = Image.open(os.path.join(BRON, model + ".png")).convert("RGBA")
    tw, th = geo["description"]["texture_width"], geo["description"]["texture_height"]
    if img.size != (tw * SCHAAL, th * SCHAAL):
        img = img.resize((tw * SCHAAL, th * SCHAAL), Image.NEAREST)
    if fid == "streng_dicht":
        extra = Image.new("RGBA", (img.width, img.height + 8 * SCHAAL), (0, 0, 0, 0))
        extra.paste(img, (0, 0))
        for i, k in enumerate(KAPKLEUR):
            extra.paste(k + (255,), (i * 8 * SCHAAL, img.height, (i + 1) * 8 * SCHAAL, img.height + 8 * SCHAAL))
        hoofd = [b for b in geo["bones"] if b["name"] == "hoofd"][0]
        for o, s, n in vizier(geo):
            hoofd["cubes"].append({"origin": [float(v) for v in o], "size": [float(v) for v in s],
                                   "uv": {z: {"uv": [n * 8.0 + 2, th + 2.0], "uv_size": [2.0, 2.0]} for z in ("north", "south", "east", "west", "up", "down")}})
        img = extra
    geo, pak = vul(geo, img)
    geckodraai.geo(geo)
    geo["description"]["identifier"] = "geometry.vr_zone10_npc_" + fid
    bones = {b["name"] for b in geo["bones"]}
    m = os.path.join(GUHS, "geckolib", "models", "entity", f"vr_zone10_npc_{fid}.geo.json")
    schrijf(m, json.dumps({"format_version": "1.12.0", "minecraft:geometry": [geo]}, separators=(",", ":")) + "\n")
    schrijf(os.path.join(GUHS, "geckolib", "animations", "entity", f"vr_zone10_npc_{fid}.animation.json"),
            json.dumps({"format_version": "1.8.0", "animations": geckodraai.anims(animaties(bones), geo["bones"])}, indent=1) + "\n")
    buf = io.BytesIO()
    pak.quantize(256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save(buf, "PNG", optimize=True)
    p = os.path.join(GUHS, "textures", "entity", f"vr_zone10_npc_{fid}.png")
    with open(p, "wb") as f:
        f.write(buf.getvalue())
    print(f"{fid:14s} {pak.size} {len(buf.getvalue()) // 1024} kB, {sum(len(b.get('cubes', [])) for b in geo['bones'])} cubes")


def golf(hoek, as_=0, t=2.0):
    """A rotation there and back on one axis."""
    v = [0.0, 0.0, 0.0]
    v[as_] = hoek
    return {"0.0": [0, 0, 0], str(t / 4): v, str(t / 2): [0, 0, 0], str(3 * t / 4): [-x for x in v], str(t): [0, 0, 0]}


def animaties(b):
    def maak(lengte, loop, delen):
        return {"loop": loop, "animation_length": lengte, "bones": {k: v for k, v in delen.items() if k in b}}
    romp = "body" if "body" in b else "borst" if "borst" in b else "romp"
    adem = {"scale": {"0.0": [1, 1, 1], "1.5": [1.012, 0.988, 1.012], "3.0": [1, 1, 1]}}
    zweef = {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.9, 0], "3.0": [0, 0, 0]}}
    idle = {romp: adem, "hoofd": {"rotation": golf(3, 1, 3.0)}, "arm_l": {"rotation": golf(2, 2, 3.0)}, "arm_r": {"rotation": golf(-2, 2, 3.0)},
            "tail": {"rotation": golf(8, 1, 3.0)}, "boompje": {"rotation": golf(3, 2, 3.0)}, "helm": {"rotation": golf(2, 1, 3.0)} if "borst" in b else {},
            "hand_l": zweef, "hand_r": zweef, "oor_l": {"rotation": golf(5, 2, 3.0)}, "oor_r": {"rotation": golf(-5, 2, 3.0)}}
    idle = {k: v for k, v in idle.items() if v}
    loop = {"leg_l": {"rotation": golf(28, 0, 0.8)}, "leg_r": {"rotation": golf(-28, 0, 0.8)}, "arm_l": {"rotation": golf(-16, 0, 0.8)},
            "arm_r": {"rotation": golf(16, 0, 0.8)}, romp: {"rotation": golf(2, 2, 0.8)}}
    blij = {romp: {"position": {"0.0": [0, 0, 0], "0.25": [0, 4, 0], "0.5": [0, 0, 0], "0.75": [0, 3, 0], "1.0": [0, 0, 0]}},
            "hoofd": {"rotation": golf(8, 2, 1.0)}, "arm_l": {"rotation": golf(18, 2, 1.0)}, "arm_r": {"rotation": golf(-18, 2, 1.0)}}
    zit = {romp: adem, "hoofd": {"rotation": golf(4, 0, 3.0)}}
    return {"idle": maak(3.0, True, idle), "walk": maak(0.8, True, loop), "zit": maak(3.0, True, zit), "blij": maak(1.0, False, blij)}


def schrijf(pad, tekst):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        f.write(tekst)


if __name__ == "__main__":
    if len(sys.argv) > 1:
        BRON = sys.argv[1]
    for _f, _m in FIGUREN.items():
        bouw(_f, _m)
