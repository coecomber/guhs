"""
1.11 survival vadskracht T1-T3 (VASTELAND_REVAMP.md Ronde 6/9/10/18; Java: feature/vksurvival, ids in guhs_vw_tools/Z7_IDS.md
"survival"): the copper/brass steampunk set for the overworld.

  T1 Knutselen  Messingmengsel -> Messingstaaf (Guhoven only), the brass blocks, the copper plates and pipes (four stages of
                weathering + waxed, NeoForge data maps oxidizables/waxables), the Vadsdrukmeter, Vadsas and the gears
  T2 Zout       Mastpaal, Vadsmast, Vadskabel, Vadscel, Vadslift + Liftknop + the cage model
  T3 Saus       Sluisdeur, Vadspoort, Ophaalbrugsegment, Drukmeter-display (recipe card "knabbelende machines")

The guhs:vw_* deco blocks are NOT touched (they stay uncraftable); some of their textures are only referenced.
Everything here: textures (vanilla copper stages from the client jar as the base, see vadswatt_deco_tex.van), block and
standalone models (models/block/vk/), blockstates, 26.1 item definitions, loot, tags, recipes, data maps and the texts
(nl_nl, en_us = the same Dutch).

    python tools/features/vk_survival.py        (from the project root; idempotent)
"""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import vadswatt_deco_tex as TX  # noqa: E402
import vadskracht as VK  # noqa: E402

R = os.path.join("src", "main", "resources")
A = os.path.join(R, "assets", "guhs")
D = os.path.join(R, "data", "guhs")
TEXB = os.path.join(A, "textures", "block", "vk")
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
# arms are authored pointing north
ARM_ROT = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}
AS_DIRS = {"x": ("east", "west"), "y": ("up", "down"), "z": ("north", "south")}
BOCHTEN = {"noord_oost": ("north", "east"), "noord_west": ("north", "west"), "zuid_oost": ("south", "east"), "zuid_west": ("south", "west"),
           "noord_boven": ("north", "up"), "noord_onder": ("north", "down"), "zuid_boven": ("south", "up"), "zuid_onder": ("south", "down"),
           "oost_boven": ("east", "up"), "oost_onder": ("east", "down"), "west_boven": ("west", "up"), "west_onder": ("west", "down")}
# (suffix, texture word, vanilla base, vanilla cut, Dutch adjective)
FASEN = [("", "nieuw", "copper_block", "cut_copper", ""),
         ("_blootgesteld", "blootgesteld", "exposed_copper", "exposed_cut_copper", "Blootgestelde "),
         ("_verweerd", "verweerd", "weathered_copper", "weathered_cut_copper", "Verweerde "),
         ("_geoxideerd", "geoxideerd", "oxidized_copper", "oxidized_cut_copper", "Geoxideerde ")]
SOORTEN = ["koperplaat", "koperklinkplaat", "koperbuis", "koperbuis_bocht", "koperbuis_klep"]
SOORT_NAAM = {"koperplaat": "koperen plaat", "koperklinkplaat": "koperen klinknagelplaat", "koperbuis": "koperen buis",
              "koperbuis_bocht": "koperen buisbocht", "koperbuis_klep": "koperen klep"}

WRITTEN = []


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")
    WRITTEN.append(path)


def tag(path, values):
    full = os.path.join(R, "data", path + ".json")
    data = json.load(open(full, encoding="utf-8")) if os.path.exists(full) else {"replace": False, "values": []}
    for v in values:
        if v not in data["values"]:
            data["values"].append(v)
    w(full, data)


def save(img, *pad):
    full = os.path.join(A, "textures", *pad)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)


def tex(naam):
    return "guhs:block/vk/" + naam


# =====================================================================================================================
# textures
# =====================================================================================================================
MESSING, ROZE = TX.MESSING, TX.ROZE


def ruis(stops, seed, lo=0.35, hi=0.7, var=0.06):
    rng = np.random.default_rng(seed)
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = TX.ramp(stops, lo + (hi - lo) * (0.5 + 0.5 * np.sin(x * 0.7 + y * 0.3)) + rng.normal(0, var))
    return im


def gemiddeld(im):
    a = np.asarray(im.convert("RGBA")).astype(float)
    return tuple(int(v) for v in a[..., :3].reshape(-1, 3).mean(0))


def licht(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


def textures():
    os.makedirs(TEXB, exist_ok=True)
    s = lambda im, n: im.save(os.path.join(TEXB, n + ".png"))
    # --- brass
    messing = TX.herkleur(TX.van("gold_block"), MESSING, 1.0, 0.0)
    s(messing, "messing")
    s(TX.herkleur(TX.van("gold_block"), MESSING, 0.7, -0.1), "messing_donker")
    blok = TX.rand(messing.copy(), TX.ramp(MESSING, 0.95), TX.ramp(MESSING, 0.15))
    s(blok, "messingblok")
    plaat = TX.herkleur(TX.van("smooth_stone"), MESSING, 1.1, 0.05)
    TX.rand(plaat, TX.ramp(MESSING, 0.95), TX.ramp(MESSING, 0.2))
    s(plaat, "messingplaat")
    kl = plaat.copy()
    for x, y in ((2, 2), (12, 2), (2, 12), (12, 12), (7, 2), (7, 12), (2, 7), (12, 7)):
        TX.klinknagel(kl, x, y, TX.ramp(MESSING, 1.0), TX.ramp(MESSING, 0.1))
    s(kl, "messing_klinkplaat")
    gp = plaat.copy()
    gl = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    gpx, glx = gp.load(), gl.load()
    for y in range(3, 13):
        for x in range(3, 13):
            c = TX.ramp(ROZE, 0.45 + 0.4 * (1 - (abs(x - 7.5) + abs(y - 7.5)) / 9))
            gpx[x, y] = c
            glx[x, y] = c
    s(gp, "messing_gloeiplaat")
    s(gl, "messing_gloeiplaat_gloed")
    # --- pink glow, the flange of brass
    s(ruis(ROZE, 7, 0.5, 0.85), "gloed")
    # --- copper per stage
    for suf, woord, basis, cut, _ in FASEN:
        b = TX.van(basis)
        c = TX.van(cut)
        hl, dk = licht(gemiddeld(b), 1.25), licht(gemiddeld(b), 0.6)
        p = c.copy()
        TX.rand(p, hl, dk)
        s(p, f"koperplaat_{woord}")
        k = b.copy()
        TX.rand(k, hl, dk)
        for x, y in ((2, 2), (12, 2), (2, 12), (12, 12), (7, 2), (7, 12)):
            TX.klinknagel(k, x, y, hl, dk)
        s(k, f"koperklinkplaat_{woord}")
        buis = b.copy()
        px = buis.load()
        for i in range(16):
            for x in (5, 6):
                px[x, i] = hl
            px[10, i] = dk
            if i % 8 == 0:
                for x in range(16):
                    px[x, i] = dk
        s(buis, f"koperbuis_{woord}")
        rand = c.copy()
        TX.rand(rand, hl, dk)
        for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
            TX.klinknagel(rand, x, y, hl, dk)
        s(rand, f"koperbuis_rand_{woord}")
    # --- valve wheel (brass ring with spokes, a green or red knob)
    for staat, knop in (("open", (110, 230, 120, 255)), ("dicht", (235, 80, 80, 255))):
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(im)
        d.ellipse((1, 1, 14, 14), outline=TX.ramp(MESSING, 0.85), width=2)
        d.line((3, 8, 12, 8), fill=TX.ramp(MESSING, 0.6))
        d.line((8, 3, 8, 12), fill=TX.ramp(MESSING, 0.6))
        d.rectangle((6, 6, 9, 9), fill=knop)
        s(im, f"klepwiel_{staat}")
    # --- the gauge: cream dial with ticks on a 270 degree arc, the last part red, in a copper rim
    im = TX.van("copper_block").copy()
    d = ImageDraw.Draw(im)
    d.ellipse((3, 3, 12, 12), fill=(246, 236, 214, 255), outline=(150, 84, 58, 255))
    for i in range(11):
        a = np.radians(-135 + i * 27 - 90)
        x, y = 7.5 + 4.0 * np.cos(a), 7.5 + 4.0 * np.sin(a)
        im.putpixel((int(round(x)), int(round(y))), (200, 40, 40, 255) if i >= 9 else (60, 40, 40, 255))
    s(im, "drukmeter_voor")
    s(TX.rand(TX.van("copper_block").copy(), (230, 150, 120, 255), (110, 56, 38, 255)), "drukmeter_zij")
    s(Image.new("RGBA", (16, 16), (225, 40, 60, 255)), "naald")
    # --- the display: brass frame, dark pink screen
    im = plaat.copy()
    d = ImageDraw.Draw(im)
    d.rectangle((2, 3, 13, 12), fill=(48, 14, 36, 255), outline=TX.ramp(MESSING, 0.25))
    s(im, "display_voor")
    # --- gears, axle
    s(TX.herkleur(TX.van("iron_block"), MESSING, 0.9, 0.05), "tandwiel")
    asx = TX.herkleur(TX.van("iron_block"), [(60, 60, 70), (120, 120, 132), (190, 190, 200)], 1.0, 0.0)
    s(asx, "as")
    # --- lift: motor sides, top grate, button, cage
    zij = TX.van("copper_block").copy()
    d = ImageDraw.Draw(zij)
    d.ellipse((4, 4, 11, 11), outline=TX.ramp(MESSING, 0.8), width=2)
    d.rectangle((7, 7, 8, 8), fill=TX.ramp(MESSING, 0.4))
    TX.rand(zij, (230, 150, 120, 255), (110, 56, 38, 255))
    s(zij, "vadslift_zij")
    raam = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    ImageDraw.Draw(raam).rectangle((6, 6, 9, 9), fill=TX.ramp(ROZE, 0.75))
    s(raam, "vadslift_raam")
    top = TX.van("copper_grate").copy() if _heeft("copper_grate") else zij.copy()
    s(top, "vadslift_boven")
    knop = plaat.copy()
    ImageDraw.Draw(knop).ellipse((5, 5, 10, 10), fill=TX.ramp(ROZE, 0.55))
    s(knop, "liftknop")
    knop2 = plaat.copy()
    ImageDraw.Draw(knop2).ellipse((5, 5, 10, 10), fill=TX.ramp(ROZE, 0.95))
    s(knop2, "liftknop_aan")
    # --- doors: sluice panel, portcullis grid, drawbridge deck
    sl = TX.van("copper_block").copy()
    TX.rand(sl, (230, 150, 120, 255), (110, 56, 38, 255))
    d = ImageDraw.Draw(sl)
    d.line((0, 5, 15, 5), fill=(110, 56, 38, 255))
    d.line((0, 10, 15, 10), fill=(110, 56, 38, 255))
    for x in (2, 13):
        for y in (2, 7, 12):
            TX.klinknagel(sl, x, y, (240, 172, 140, 255), (110, 56, 38, 255))
    s(sl, "sluisdeur")
    pt = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(pt)
    for x in (1, 6, 11):
        d.rectangle((x, 0, x + 2, 15), fill=TX.ramp(MESSING, 0.7))
    for y in (2, 9):
        d.rectangle((0, y, 15, y + 1), fill=TX.ramp(MESSING, 0.45))
    s(pt, "vadspoort")
    dek = TX.herkleur(TX.van("spruce_planks"), [(60, 36, 22), (96, 60, 36), (140, 96, 60)], 1.0, 0.0)
    d = ImageDraw.Draw(dek)
    for y in (1, 14):
        d.line((0, y, 15, y), fill=(200, 116, 86, 255))
    s(dek, "ophaalbrug")
    # --- cage
    s(TX.van("copper_block"), "kooi")
    # --- items
    it = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(it)
    d.polygon([(2, 10), (5, 6), (13, 6), (14, 9), (11, 13), (3, 13)], fill=TX.ramp(MESSING, 0.6))
    d.polygon([(5, 6), (13, 6), (11, 8), (4, 8)], fill=TX.ramp(MESSING, 0.95))
    d.line((3, 13, 11, 13), fill=TX.ramp(MESSING, 0.2))
    save(it, "item", "messingstaaf.png")
    it = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rng = np.random.default_rng(91)
    d = ImageDraw.Draw(it)
    d.ellipse((2, 7, 13, 14), fill=(200, 116, 86, 255))
    for _ in range(26):
        x, y = int(rng.integers(3, 13)), int(rng.integers(7, 14))
        it.putpixel((x, y), (250, 214, 110, 255) if rng.random() < 0.5 else (160, 84, 58, 255))
    save(it, "item", "messingmengsel.png")
    it = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(it)
    d.rectangle((3, 2, 12, 3), fill=TX.ramp(MESSING, 0.6))
    d.rectangle((3, 12, 12, 13), fill=TX.ramp(MESSING, 0.6))
    for y in range(4, 12):
        d.line((4, y, 11, y), fill=(200, 116, 86, 255) if y % 2 else (160, 84, 58, 255))
    d.line((11, 8, 15, 12), fill=(200, 116, 86, 255))
    save(it, "item", "vadskabel.png")
    # --- the cable (entity texture, u along the cable)
    for naam, a, b in (("vk_kabel", (160, 84, 58, 255), (215, 130, 96, 255)), ("vk_kabel_aan", (230, 90, 180, 255), (255, 200, 240, 255))):
        im = Image.new("RGBA", (16, 16), a)
        px = im.load()
        for x in range(16):
            for y in range(16):
                if (x + y) % 4 < 2:
                    px[x, y] = b
        save(im, "entity", naam + ".png")


def _heeft(n):
    try:
        TX.van(n)
        return True
    except KeyError:
        return False


# =====================================================================================================================
# models
# =====================================================================================================================
FACES = {"n": "north", "e": "east", "s": "south", "w": "west", "u": "up", "d": "down"}


def _uv(face, f, t):
    x1, y1, z1 = f
    x2, y2, z2 = t
    uv = {"north": [16 - x2, 16 - y2, 16 - x1, 16 - y1], "south": [x1, 16 - y2, x2, 16 - y1],
          "west": [z1, 16 - y2, z2, 16 - y1], "east": [16 - z2, 16 - y2, 16 - z1, 16 - y1],
          "up": [x1, z1, x2, z2], "down": [x1, 16 - z2, x2, 16 - z1]}[face]
    out = []
    for (a, b) in ((uv[0], uv[2]), (uv[1], uv[3])):
        if b - a > 16:
            a, b = 0, 16
        while a < 0:
            a, b = a + 16, b + 16
        while b > 16:
            a, b = a - 16, b - 16
        out += [a, b]
    return [round(out[0], 3), round(out[2], 3), round(out[1], 3), round(out[3], 3)]


def el(f, t, tx, faces="neswud", rot=None, emis=None, uv=None):
    """An element. tx: a texture variable (without #) or {face letter: variable}."""
    e = {"from": list(f), "to": list(t), "faces": {}}
    for k in faces:
        n = tx.get(k, tx.get("*")) if isinstance(tx, dict) else tx
        if n is None:
            continue
        face = FACES[k]
        e["faces"][face] = {"uv": uv or _uv(face, f, t), "texture": "#" + n}
    if rot:
        e["rotation"] = {"angle": rot[0], "axis": rot[1], "origin": list(rot[2])}
    if emis is not None:
        e["light_emission"] = emis
    return e


def mdl(naam, textures, elements, parent="minecraft:block/block"):
    t = dict(textures)
    t.setdefault("particle", next(iter(textures.values())))
    w(os.path.join(A, "models", "block", "vk", naam + ".json"), {"parent": parent, "textures": t, "elements": elements})
    return "guhs:block/vk/" + naam


def cube(naam, t):
    w(os.path.join(A, "models", "block", "vk", naam + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": t}})
    return "guhs:block/vk/" + naam


def item(id_, model):
    w(os.path.join(A, "items", id_ + ".json"), {"model": {"type": "minecraft:model", "model": model}})


def plat_item(id_):
    w(os.path.join(A, "models", "item", id_ + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"guhs:item/{id_}"}})
    item(id_, f"guhs:item/{id_}")


def variants(id_, v):
    w(os.path.join(A, "blockstates", id_ + ".json"), {"variants": v})


def multipart(id_, parts):
    w(os.path.join(A, "blockstates", id_ + ".json"), {"multipart": parts})


def buis_modellen(woord):
    tx = {"b": tex(f"koperbuis_{woord}"), "r": tex(f"koperbuis_rand_{woord}"), "g": tex("gloed")}
    hub = [el((5, 5, 5), (11, 11, 11), "b")]
    arm = [el((5, 5, 0.5), (11, 11, 5), "b", "ewud"), el((4, 4, 0), (12, 12, 1.5), "r")]
    glow_arm = [el((7, 11, 2), (9, 11.3, 5), "g", "neswu", emis=15)]
    glow_hub = [el((6.5, 11, 6.5), (9.5, 11.3, 9.5), "g", "neswu", emis=15)]
    m = {"hub": mdl(f"koperbuis_{woord}_hub", tx, hub), "hub_aan": mdl(f"koperbuis_{woord}_hub_aan", tx, hub + glow_hub),
         "arm": mdl(f"koperbuis_{woord}_arm", tx, arm), "arm_aan": mdl(f"koperbuis_{woord}_arm_aan", tx, arm + glow_arm)}
    # item models: a straight one, an elbow, a valve
    recht = [el((5, 5, 0.5), (11, 11, 15.5), "b"), el((4, 4, 0), (12, 12, 1.5), "r"), el((4, 4, 14.5), (12, 12, 16), "r")]
    bocht = [el((5, 5, 0.5), (11, 11, 11), "b"), el((5, 0.5, 5), (11, 5, 11), "b"), el((4, 4, 0), (12, 12, 1.5), "r"),
             el((4, 0, 4), (12, 1.5, 12), "r")]
    m["item_recht"] = mdl(f"koperbuis_{woord}_item", tx, recht)
    m["item_bocht"] = mdl(f"koperbuis_bocht_{woord}_item", tx, bocht)
    wtx = dict(tx, k=tex("klepwiel_open"), m=tex("messing"))
    m["item_klep"] = mdl(f"koperbuis_klep_{woord}_item", wtx, recht + wiel_els("k"))
    return m


def wiel_els(k):
    return [el((7.5, 11, 7.5), (8.5, 13, 8.5), "m"), el((4, 13, 4), (12, 14, 12), k, uv=[0, 0, 16, 16])]


def koper_blokken():
    out = []
    for suf, woord, *_ in FASEN:
        cube(f"koperplaat_{woord}", tex(f"koperplaat_{woord}"))
        cube(f"koperklinkplaat_{woord}", tex(f"koperklinkplaat_{woord}"))
        m = buis_modellen(woord)
        for gw in ("", "_gewaxt"):
            for soort in SOORTEN:
                id_ = f"vk_{soort}{suf}{gw}"
                out.append(id_)
                if soort in ("koperplaat", "koperklinkplaat"):
                    variants(id_, {"": {"model": f"guhs:block/vk/{soort}_{woord}"}})
                    item(id_, f"guhs:block/vk/{soort}_{woord}")
                    continue
                parts = []
                for aan in ("false", "true"):
                    hub = m["hub_aan" if aan == "true" else "hub"]
                    arm = m["arm_aan" if aan == "true" else "arm"]
                    parts.append({"when": {"aan": aan}, "apply": {"model": hub}})
                    for d in ("north", "east", "south", "west", "up", "down"):
                        if soort == "koperbuis_bocht":
                            waar = "|".join(b for b, ds in BOCHTEN.items() if d in ds)
                            when = {"bocht": waar, "aan": aan}
                        else:
                            when = {"axis": next(a for a, ds in AS_DIRS.items() if d in ds), "aan": aan}
                        parts.append({"when": when, "apply": dict(model=arm, **ARM_ROT[d])})
                if soort == "koperbuis_klep":
                    for staat in ("open", "dicht"):
                        wm = mdl(f"klepwiel_{staat}", {"m": tex("messing"), "k": tex(f"klepwiel_{staat}")}, wiel_els("k"))
                        o = "true" if staat == "open" else "false"
                        parts.append({"when": {"open": o, "axis": "x|z"}, "apply": {"model": wm}})
                        parts.append({"when": {"open": o, "axis": "y"}, "apply": {"model": wm, "x": 90}})
                multipart(id_, parts)
                item(id_, m["item_" + {"koperbuis": "recht", "koperbuis_bocht": "bocht", "koperbuis_klep": "klep"}[soort]])
    return out


def rest_blokken():
    ids = []
    # brass
    for id_, t in (("vk_messingblok", "messingblok"), ("vk_messingplaat", "messingplaat"), ("vk_messing_klinkplaat", "messing_klinkplaat")):
        variants(id_, {"": {"model": cube(t, tex(t))}})
        item(id_, f"guhs:block/vk/{t}")
        ids.append(id_)
    gm = mdl("messing_gloeiplaat", {"p": tex("messing_gloeiplaat"), "g": tex("messing_gloeiplaat_gloed")},
             [el((0, 0, 0), (16, 16, 16), "p"), el((-0.01, -0.01, -0.01), (16.01, 16.01, 16.01), "g", emis=15)])
    variants("vk_messing_gloeiplaat", {"": {"model": gm}})
    item("vk_messing_gloeiplaat", gm)
    ids.append("vk_messing_gloeiplaat")
    # the gauge (facing north: dial on the south wall, front at z 12) and its needle
    mt = {"v": tex("drukmeter_voor"), "z": tex("drukmeter_zij")}
    meter = mdl("drukmeter", mt, [el((3, 3, 12), (13, 13, 16), {"n": "v", "*": "z"}), el((4, 4, 11.5), (12, 12, 12), "z", "ewud")])
    variants("vk_drukmeter", {f"facing={f}": dict(model=meter, **({"y": r} if r else {})) for f, r in ROT.items()})
    item("vk_drukmeter", meter)
    mdl("naald", {"n": tex("naald"), "m": tex("messing")}, [el((7.6, 8, 11.1), (8.4, 12.3, 11.4), "n", emis=15),
                                                          el((7.2, 7.2, 11.0), (8.8, 8.8, 11.5), "m")])
    # the display (front at z 13)
    dt = {"v": tex("display_voor"), "z": tex("messingplaat")}
    disp = mdl("drukmeter_display", dt, [el((0, 1, 13), (16, 15, 16), {"n": "v", "*": "z"})])
    variants("vk_drukmeter_display", {f"facing={f}": dict(model=disp, **({"y": r} if r else {})) for f, r in ROT.items()})
    item("vk_drukmeter_display", disp)
    ids += ["vk_drukmeter", "vk_drukmeter_display"]
    # gears and axle: standalone parts (around the z axis), the block itself only gives particles
    leeg = os.path.join(A, "models", "block", "vk", "draai_leeg.json")
    w(leeg, {"textures": {"particle": tex("tandwiel")}})
    gt = {"t": tex("tandwiel"), "n": tex("messing_donker"), "g": tex("gloed")}
    lichaam = [el((3, 3, 6), (13, 13, 10), "t"), el((3, 3, 6), (13, 13, 10), "t", rot=(45, "z", (8, 8, 8)))]
    tanden = []
    for a in (0, 22.5, 45, -22.5):
        tanden.append(el((0, 6.5, 6.5), (16, 9.5, 9.5), "t", rot=(a, "z", (8, 8, 8)) if a else None))
    for a in (0, 22.5, -22.5, 45):
        tanden.append(el((6.5, 0, 6.5), (9.5, 16, 9.5), "t", rot=(a, "z", (8, 8, 8)) if a else None))
    tw = mdl("tandwiel", gt, lichaam + tanden + [el((6, 6, 5), (10, 10, 11), "n")])
    mdl("tandwiel_aan", gt, lichaam + tanden + [el((6, 6, 5), (10, 10, 11), "g", emis=15)])
    at = {"a": tex("as"), "m": tex("messing"), "g": tex("gloed")}
    rod = [el((6.5, 6.5, 0), (9.5, 9.5, 16), "a")]
    asm = mdl("as", at, rod + [el((6.2, 6.2, 3), (9.8, 9.8, 4), "m"), el((6.2, 6.2, 12), (9.8, 9.8, 13), "m")])
    mdl("as_aan", at, rod + [el((6.2, 6.2, 3), (9.8, 9.8, 4), "g", emis=15), el((6.2, 6.2, 12), (9.8, 9.8, 13), "g", emis=15)])
    for id_ in ("vk_as", "vk_tandwiel", "vk_tandwiel_groot", "vk_tandwiel_reus"):
        variants(id_, {"": {"model": "guhs:block/vk/draai_leeg"}})
        item(id_, asm if id_ == "vk_as" else tw)
        ids.append(id_)
    # masts
    pt = {"v": "guhs:block/vadswatt/vakwerk", "k": "guhs:block/vadswatt/koper_glad"}
    paal = mdl("mastpaal", pt, [el((5, 0, 5), (11, 16, 11), "v"), el((4.5, 0, 4.5), (11.5, 1, 11.5), "k")])
    variants("vk_mastpaal", {"aan=false": {"model": paal}, "aan=true": {"model": paal}})
    item("vk_mastpaal", paal)
    for aan, iso in (("true", "guhs:block/vadswatt/isolator"), ("false", "guhs:block/vadswatt/isolator_uit")):
        mt = {"v": "guhs:block/vadswatt/vakwerk", "k": "guhs:block/vadswatt/koper_glad", "i": iso, "m": tex("messing")}
        m = mdl("vadsmast" + ("_aan" if aan == "true" else ""), mt, [
            el((5, 0, 5), (11, 10, 11), "v"), el((3, 10, 3), (13, 12, 13), "k"), el((6, 12, 6), (10, 15, 10), "i", emis=12 if aan == "true" else None),
            el((7, 15, 7), (9, 16, 9), "m")])
    variants("vk_vadsmast", {"aan=true": {"model": "guhs:block/vk/vadsmast_aan"}, "aan=false": {"model": "guhs:block/vk/vadsmast"}})
    item("vk_vadsmast", "guhs:block/vk/vadsmast_aan")
    ids += ["vk_mastpaal", "vk_vadsmast"]
    # the lift motor, the button, the cage
    lt = {"z": tex("vadslift_zij"), "b": tex("vadslift_boven"), "r": tex("vadslift_raam")}
    motor = [el((0, 0, 0), (16, 16, 16), {"u": "b", "*": "z"})]
    ramen = [el((-0.01, -0.01, -0.01), (16.01, 16.01, 16.01), "r", "nesw", emis=15)]
    variants("vk_vadslift", {"aan=false": {"model": mdl("vadslift", lt, motor)}, "aan=true": {"model": mdl("vadslift_aan", lt, motor + ramen)}})
    item("vk_vadslift", "guhs:block/vk/vadslift_aan")
    for p, t in (("false", "liftknop"), ("true", "liftknop_aan")):
        mdl(t, {"k": tex(t), "m": tex("messing")}, [el((5, 4, 14), (11, 12, 16), {"n": "k", "*": "m"}, emis=10 if p == "true" else None)])
    variants("vk_liftknop", {f"facing={f},powered={p}": dict(model="guhs:block/vk/" + ("liftknop_aan" if p == "true" else "liftknop"),
                                                             **({"y": r} if r else {})) for f, r in ROT.items() for p in ("false", "true")})
    item("vk_liftknop", "guhs:block/vk/liftknop")
    ids += ["vk_vadslift", "vk_liftknop"]
    kt = {"k": tex("kooi"), "m": tex("messing"), "g": tex("gloed")}
    kooi = [el((0.5, 0, 0.5), (15.5, 1, 15.5), "k"), el((0.5, 31, 0.5), (15.5, 32, 15.5), "k")]
    for x, z in ((0.5, 0.5), (14.5, 0.5), (0.5, 14.5), (14.5, 14.5)):
        kooi.append(el((x, 1, z), (x + 1, 31, z + 1), "m"))
    for i in (4, 7.5, 11):
        kooi += [el((i, 1, 0.6), (i + 0.6, 31, 1.2), "k"), el((i, 1, 14.8), (i + 0.6, 31, 15.4), "k"),
                 el((0.6, 1, i), (1.2, 31, i + 0.6), "k"), el((14.8, 1, i), (15.4, 31, i + 0.6), "k")]
    for y in (11, 21):
        kooi += [el((1, y, 0.6), (15, y + 1, 1.2), "m"), el((1, y, 14.8), (15, y + 1, 15.4), "m"),
                 el((0.6, y, 1), (1.2, y + 1, 15), "m"), el((14.8, y, 1), (15.4, y + 1, 15), "m")]
    mdl("liftkooi", kt, kooi)
    mdl("liftkooi_lamp", kt, [el((6, 29.5, 6), (10, 31, 10), "g", emis=15)])
    # doors (facing north: the plane across z; the drawbridge folds up against the south side)
    dt = {"s": tex("sluisdeur"), "p": tex("vadspoort"), "o": tex("ophaalbrug"), "k": tex("koperplaat_nieuw")}
    mods = {"vk_sluisdeur": (mdl("sluisdeur", dt, [el((0, 0, 6), (16, 16, 10), "s")]), mdl("sluisdeur_open", dt, [el((0, 13, 6), (16, 16, 10), "s")])),
            "vk_vadspoort": (mdl("vadspoort", dt, [el((0, 0, 7), (16, 16, 9), "p", uv=[0, 0, 16, 16])]),
                             mdl("vadspoort_open", dt, [el((0, 13, 7), (16, 16, 9), "p")])),
            "vk_ophaalbrug": (mdl("ophaalbrug_op", dt, [el((0, 0, 13), (16, 16, 16), {"n": "o", "s": "o", "*": "k"})]),
                              mdl("ophaalbrug_neer", dt, [el((0, 0, 0), (16, 3, 16), {"u": "o", "d": "o", "*": "k"})]))}
    for id_, (dicht, open_) in mods.items():
        variants(id_, {f"facing={f},aan={a}": dict(model=open_ if a == "true" else dicht, **({"y": r} if r else {}))
                       for f, r in ROT.items() for a in ("false", "true")})
        item(id_, dicht)
        ids.append(id_)
    return ids


def vadscel():
    """The Vadscel: a Knabbelbatterij-style face block (feature/vadskracht batterij helper)."""
    import types

    def _save(img, *pad):
        save(img, *pad)

    h = types.SimpleNamespace(A=A, D=D, w=w, save=_save, add_tag=tag,
                              self_drop=lambda name, it=None: None)
    VK.batterij(h, "vk_vadscel", (200, 116, 86), (255, 140, 205))
    item("vk_vadscel", "guhs:item/vk_vadscel")


# =====================================================================================================================
# data: loot, tags, recipes, data maps
# =====================================================================================================================
ZOUT, KAART = "guhs:zoutkristal", "guhs:techquest_recept_machines"


def shaped(naam, pattern, key, result, count=1):
    w(os.path.join(D, "recipe", naam + ".json"), {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
                                                  "key": key, "result": {"id": result, "count": count}})


def shapeless(naam, ingredients, result, count=1):
    w(os.path.join(D, "recipe", naam + ".json"), {"type": "minecraft:crafting_shapeless", "category": "misc",
                                                  "ingredients": ingredients, "result": {"id": result, "count": count}})


def data(blokken):
    for b in blokken:
        w(os.path.join(D, "loot_table", "blocks", b + ".json"), {"type": "minecraft:block", "pools": [{
            "rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"guhs:{b}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}], "random_sequence": f"guhs:blocks/{b}"})
    tag("minecraft/tags/block/mineable/pickaxe", [f"guhs:{b}" for b in blokken])
    knopen = [b for b in blokken if b.startswith(("vk_koperbuis",)) or b in (
        "vk_drukmeter", "vk_drukmeter_display", "vk_as", "vk_tandwiel", "vk_tandwiel_groot", "vk_tandwiel_reus", "vk_mastpaal",
        "vk_vadsmast", "vk_vadscel", "vk_vadslift", "vk_sluisdeur", "vk_vadspoort", "vk_ophaalbrug")]
    tag("guhs/tags/block/vadskracht", [f"guhs:{b}" for b in knopen])
    # weathering + wax (NeoForge data maps: they merge with NeoForge's own vanilla entries)
    ox, wax = {}, {}
    for soort in SOORTEN:
        for i, (suf, *_r) in enumerate(FASEN):
            if i + 1 < len(FASEN):
                ox[f"guhs:vk_{soort}{suf}"] = {"next_oxidation_stage": f"guhs:vk_{soort}{FASEN[i + 1][0]}"}
            wax[f"guhs:vk_{soort}{suf}"] = {"waxed": f"guhs:vk_{soort}{suf}_gewaxt"}
            shapeless(f"vk_{soort}{suf}_gewaxt", [f"guhs:vk_{soort}{suf}", "minecraft:honeycomb"], f"guhs:vk_{soort}{suf}_gewaxt")
    dm = os.path.join(R, "data", "neoforge", "data_maps", "block")
    w(os.path.join(dm, "oxidizables.json"), {"values": ox})
    w(os.path.join(dm, "waxables.json"), {"values": wax})
    # recipes. T1 Knutselen: vanilla + messing
    shapeless("messingmengsel", ["minecraft:copper_ingot", "minecraft:copper_ingot", "minecraft:copper_ingot", "minecraft:gold_ingot"],
              "guhs:messingmengsel", 4)
    M = "guhs:messingstaaf"
    shaped("vk_messingblok", ["MMM", "MMM", "MMM"], {"M": M}, "guhs:vk_messingblok")
    shapeless("messingstaaf_uit_blok", ["guhs:vk_messingblok"], M, 9)
    shaped("vk_messingplaat", ["MM", "MM"], {"M": M}, "guhs:vk_messingplaat", 4)
    shaped("vk_messing_klinkplaat", ["PN", "NP"], {"P": "guhs:vk_messingplaat", "N": "minecraft:iron_nugget"}, "guhs:vk_messing_klinkplaat", 2)
    shapeless("vk_messing_gloeiplaat", ["guhs:vk_messingplaat", "minecraft:glowstone_dust", "minecraft:pink_dye"], "guhs:vk_messing_gloeiplaat")
    C = "minecraft:copper_ingot"
    shaped("vk_koperplaat", ["CC", "CC"], {"C": C}, "guhs:vk_koperplaat", 4)
    shaped("vk_koperklinkplaat", ["PN", "NP"], {"P": "guhs:vk_koperplaat", "N": "minecraft:iron_nugget"}, "guhs:vk_koperklinkplaat", 2)
    shaped("vk_koperbuis", ["CCC"], {"C": C}, "guhs:vk_koperbuis", 6)
    shaped("vk_koperbuis_bocht", ["B ", "BB"], {"B": "guhs:vk_koperbuis"}, "guhs:vk_koperbuis_bocht", 3)
    shaped("vk_koperbuis_klep", ["M", "B"], {"M": M, "B": "guhs:vk_koperbuis"}, "guhs:vk_koperbuis_klep")
    shaped("vk_drukmeter", [" M ", "MKM", " B "], {"M": M, "K": "minecraft:compass", "B": "guhs:vk_koperbuis"}, "guhs:vk_drukmeter")
    shaped("vk_as", ["M", "M", "M"], {"M": M}, "guhs:vk_as", 4)
    shaped("vk_tandwiel", [" M ", "MAM", " M "], {"M": M, "A": "guhs:vk_as"}, "guhs:vk_tandwiel", 2)
    shaped("vk_tandwiel_groot", [" T ", "TMT", " T "], {"T": "guhs:vk_tandwiel", "M": M}, "guhs:vk_tandwiel_groot")
    shaped("vk_tandwiel_reus", [" G ", "GBG", " G "], {"G": "guhs:vk_tandwiel_groot", "B": "guhs:vk_messingblok"}, "guhs:vk_tandwiel_reus")
    # T2 Zout: zoutkristal, no card
    shaped("vk_mastpaal", ["C C", " Z ", "C C"], {"C": C, "Z": ZOUT}, "guhs:vk_mastpaal", 4)
    shaped("vk_vadsmast", [" G ", "MZM", " P "], {"G": "minecraft:pink_stained_glass", "M": M, "Z": ZOUT, "P": "guhs:vk_mastpaal"}, "guhs:vk_vadsmast")
    shaped("vadskabel", ["CWC", "WZW", "CWC"], {"C": C, "W": "guhs:guh_wire", "Z": ZOUT}, "guhs:vadskabel", 4)
    shaped("vk_vadscel", [" M ", "CZC", "CWC"], {"M": M, "C": C, "Z": ZOUT, "W": "guhs:guh_wire"}, "guhs:vk_vadscel")
    shaped("vk_vadslift", ["MTM", "CZC", "CWC"], {"M": M, "T": "guhs:vk_tandwiel", "C": C, "Z": ZOUT, "W": "guhs:guh_wire"}, "guhs:vk_vadslift")
    shapeless("vk_liftknop", [M, "minecraft:stone_button", ZOUT], "guhs:vk_liftknop", 2)
    # T3 Saus: the recipe card "knabbelende machines" top left (it stays in the grid)
    shaped("vk_sluisdeur", ["XPP", "PTP", "PPP"], {"X": KAART, "P": "guhs:vk_koperplaat", "T": "guhs:vk_tandwiel"}, "guhs:vk_sluisdeur", 4)
    shaped("vk_vadspoort", ["XMM", "MTM", "MMM"], {"X": KAART, "M": M, "T": "guhs:vk_tandwiel"}, "guhs:vk_vadspoort", 4)
    shaped("vk_ophaalbrug", ["X  ", "PPP", "CTC"], {"X": KAART, "P": "#minecraft:planks", "C": "guhs:vk_koperplaat", "T": "guhs:vk_tandwiel"},
           "guhs:vk_ophaalbrug", 3)
    shaped("vk_drukmeter_display", ["XM ", "DGD", "MWM"], {"X": KAART, "M": M, "D": "guhs:vk_drukmeter", "G": "minecraft:pink_stained_glass_pane",
                                                          "W": "guhs:guh_wire"}, "guhs:vk_drukmeter_display")


# =====================================================================================================================
# texts (Dutch; en_us gets the same Dutch)
# =====================================================================================================================
def teksten():
    t = {
        "item.guhs.messingmengsel": "Messingmengsel",
        "item.guhs.messingmengsel.lore": "Koper en goud: bak het in een Guhoven tot messing (een gewone oven snapt er niks van)",
        "item.guhs.messingstaaf": "Messingstaaf",
        "item.guhs.messingstaaf.lore": "Glanzend messing voor tandwielen, meters en kleppen",
        "item.guhs.vadskabel": "Vadskabel",
        "item.guhs.vadskabel.lore": "Klik op een Vadsmast en dan op een tweede, tot %s blokken ver",
        "entity.guhs.vk_liftkooi": "Liftkooi",
        "block.guhs.vk_messingblok": "Massief messingblok",
        "block.guhs.vk_messingblok.lore": "Negen messingstaven in één blok",
        "block.guhs.vk_messingplaat": "Messingpaneel",
        "block.guhs.vk_messingplaat.lore": "Gepoetst messing voor je stoomgevel",
        "block.guhs.vk_messing_klinkplaat": "Messingpaneel met klinknagels",
        "block.guhs.vk_messing_klinkplaat.lore": "Messing met klinknagels: stevig en vadsig",
        "block.guhs.vk_messing_gloeiplaat": "Gloeiend messingpaneel",
        "block.guhs.vk_messing_gloeiplaat.lore": "Messing met een roze vadsgloed",
        "block.guhs.vk_koperplaat.lore": "Verweert als koper; wax hem met honingraat, schraap hem met een bijl",
        "block.guhs.vk_koperklinkplaat.lore": "Verweert als koper; wax hem met honingraat, schraap hem met een bijl",
        "block.guhs.vk_koperbuis.lore": "Geleidt vadskracht door zijn twee uiteinden en gloeit roze bij stroom; verweert als koper",
        "block.guhs.vk_koperbuis_bocht.lore": "Een bocht in je buizen; sluip en klik met een lege hand om hem te draaien",
        "block.guhs.vk_koperbuis_klep.lore": "Klik om de klep open of dicht te draaien: dicht = alles erachter slaapt",
        "block.guhs.vk_drukmeter": "Vadsdrukmeter",
        "block.guhs.vk_drukmeter.lore": "Hang hem aan je buizen of draad: de naald toont hoe zwaar je net draait",
        "block.guhs.vk_as": "Vadsas",
        "block.guhs.vk_as.lore": "Draait mee zodra zijn net vadskracht heeft",
        "block.guhs.vk_tandwiel": "Tandwiel",
        "block.guhs.vk_tandwiel.lore": "Draait mee zodra zijn net vadskracht heeft",
        "block.guhs.vk_tandwiel_groot": "Groot tandwiel",
        "block.guhs.vk_tandwiel_groot.lore": "Een tandwiel van drie blokken breed, draait rustig mee",
        "block.guhs.vk_tandwiel_reus": "Reuzentandwiel",
        "block.guhs.vk_tandwiel_reus.lore": "Een tandwiel van vijf blokken breed: echt Vadswatt",
        "block.guhs.vk_mastpaal": "Mastpaal",
        "block.guhs.vk_mastpaal.lore": "Een koperen paal die vadskracht naar boven brengt",
        "block.guhs.vk_vadsmast": "Vadsmast",
        "block.guhs.vk_vadsmast.lore": "Span er Vadskabels mee naar andere masten, tot 48 blokken ver",
        "block.guhs.vk_vadscel": "Vadscel",
        "block.guhs.vk_vadscel.lore": "Een kleine batterij: spaart 4500 vadskracht op",
        "block.guhs.vk_vadslift": "Vadslift",
        "block.guhs.vk_vadslift.lore": "Onderaan een schacht van 1 bij 1: de liftkooi rijdt naar elke Liftknop (6 vadskracht)",
        "block.guhs.vk_liftknop": "Liftknop",
        "block.guhs.vk_liftknop.lore": "Naast de liftschacht, op borsthoogte: roept de lift naar deze verdieping",
        "block.guhs.vk_sluisdeur": "Sluisdeur",
        "block.guhs.vk_sluisdeur.lore": "Open zolang zijn net vadskracht heeft (1 per blok); een Vadsschakelaar doet hem dicht",
        "block.guhs.vk_vadspoort": "Vadspoort",
        "block.guhs.vk_vadspoort.lore": "Een valhek dat opengaat zolang zijn net vadskracht heeft (1 per blok)",
        "block.guhs.vk_ophaalbrug": "Ophaalbrugsegment",
        "block.guhs.vk_ophaalbrug.lore": "Ligt plat zolang zijn net vadskracht heeft, staat rechtop zonder (1 per blok)",
        "block.guhs.vk_drukmeter_display": "Drukmeter-display",
        "block.guhs.vk_drukmeter_display.lore": "Toont wat je net geeft, vraagt en spaart",
        "guhs.vk.klep.open": "Klep open: de vadskracht stroomt door",
        "guhs.vk.klep.dicht": "Klep dicht: alles erachter slaapt",
        "guhs.vk.meter.stand.nul": "De naald ligt stil: geen vadskracht",
        "guhs.vk.meter.stand.midden": "De naald staat op %s%%",
        "guhs.vk.meter.stand.rood": "De naald staat in het rood: te zwaar!",
        "guhs.vk.display.titel": "VADSKRACHT",
        "guhs.vk.display.los": "Niet aangesloten",
        "guhs.vk.display.geeft": "Geeft: %s VK",
        "guhs.vk.display.vraagt": "Vraagt: %s VK",
        "guhs.vk.display.batterij": "Batterij: %s%%",
        "guhs.vk.display.geen_batterij": "Geen batterij",
        "guhs.vk.display.draait": "Alles draait!",
        "guhs.vk.display.te_zwaar": "Te zwaar! -%s VK",
        "guhs.vk.display.te_groot": "Te groot net!",
        "guhs.vk.display.geen_bron": "Geen bron",
        "guhs.vk.mast.kabels": "Kabels: %s van %s",
        "guhs.vk.kabel.begin": "Kabel vast! Klik nu op een tweede Vadsmast (tot %s blokken ver)",
        "guhs.vk.kabel.zelfde": "Zelfde mast: de kabel is weer opgerold",
        "guhs.vk.kabel.ver": "Te ver! Een Vadskabel reikt %s blokken",
        "guhs.vk.kabel.vol": "Deze mast houdt al %2$s kabels",
        "guhs.vk.kabel.vast": "Kabel gespannen! Njeg, wat een vadsige lijn",
        "guhs.vk.kabel.los": "Kabel losgehaald (je krijgt hem terug)",
        "guhs.vk.lift.geen": "Geen liftschacht met een Vadslift naast deze knop",
        "guhs.vk.lift.komt": "De lift komt eraan! Ding!",
        "guhs.vk.lift.hier": "De lift staat hier al. Stap in!",
        "guhs.vk.lift.stroom": "De Vadslift heeft geen vadskracht",
        "guhs.vk.lift.dicht": "Er zit iets in de liftschacht",
        "guhs.vk.lift.bezig": "De lift is onderweg, even wachten",
        "guhs.vk.lift.instappen": "Kijk omhoog of omlaag om te rijden, sluip om uit te stappen",
        "guhs.vk.lift.aangekomen": "Verdieping %s van %s",
        "guhs.vk.lift.bovenste": "Dit is de bovenste verdieping",
        "guhs.vk.lift.onderste": "Dit is de onderste verdieping",
        "guhs.vk.lift.verdiepingen": "Verdiepingen: %s",
        "guhs.vk.deur.open": "Open (de vadskracht houdt hem open)",
        "guhs.vk.deur.dicht": "Dicht (geen vadskracht)",
        "guhs.vk.deur.omlaag": "Omlaag: je kunt erover",
        "guhs.vk.deur.omhoog": "Omhoog (geen vadskracht)",
    }
    for soort in SOORTEN:
        for suf, woord, b, c, bijv in FASEN:
            naam = SOORT_NAAM[soort]
            basis = (bijv + naam) if bijv else naam[0].upper() + naam[1:]
            t[f"block.guhs.vk_{soort}{suf}"] = basis
            t[f"block.guhs.vk_{soort}{suf}_gewaxt"] = "Gewaxte " + basis[0].lower() + basis[1:]
    return t


def lang(t):
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", taal + ".json")
        d = json.load(open(p, encoding="utf-8"))
        d.update(t)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            json.dump(d, f, indent=2, ensure_ascii=False)
            f.write("\n")


def schrijf():
    textures()
    blokken = koper_blokken() + rest_blokken() + ["vk_vadscel"]
    vadscel()
    for it in ("messingmengsel", "messingstaaf", "vadskabel"):
        plat_item(it)
    data(blokken)
    return blokken


def build(h):
    schrijf()
    for k, v in teksten().items():
        h.lang(k, v, v)


def selfcheck(blokken):
    mis = [b for b in blokken if not os.path.exists(os.path.join(A, "blockstates", b + ".json"))]
    mis += [b for b in blokken if not os.path.exists(os.path.join(A, "items", b + ".json"))]
    t = teksten()
    mis += [b for b in blokken if f"block.guhs.{b}" not in t]
    if len(blokken) != 40 + 17 + 1:
        mis.append(f"count {len(blokken)}")
    if mis:
        raise SystemExit(f"vk_survival: missing {mis}")


if __name__ == "__main__":
    b = schrijf()
    lang(teksten())
    selfcheck(b)
    print(f"vk_survival: {len(b)} blocks, {len(WRITTEN)} files, {len(teksten())} texts")
