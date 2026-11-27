"""
1.11 De Piepcape (Java: feature/vadsrijk/piepcape): Graaf Piepvel's joke cape of shed pieppiepmuisje coats. No stats; guhs, Blubs
and Schillies get BOOS when you wear it.

  * the cape texture (256x128 = the vanilla 64x32 cape layout at 4x): a patchwork of muisje pelts in their own colours
    (tools/features/piep_modellen.py: dark purple-black fleece, the fluffy cream band, grey felt ears, the glossy pink nose),
    stitched together with pink thread, a cream fluff hem, a suede lining with a little "P" label inside. Written twice: for the
    piece in the Vadsrijk cape slot (textures/vadsrijk/zichtbaar/cape_piepcape.png, U-ZICHTBAAR) and for the Kledingkast /
    Garderobe look (textures/vadsrijk/kleding/kaap_piepcape.png, T-KLEDING);
  * the item icon + item model (guhs:vr_z3_baas_piepcape);
  * the angry eyebrows every angry guh gets (textures/entity/guh_boos_wenkbrauwen.png: an overlay on the face UV that all
    512 px guh textures share, see tools/make_sleep_eyes.py);
  * the sounds: the three peacock calls from inspiration/Guh pauw geluiden (lore: guhs make peacock sounds when they see danger
    and want to warn the others) converted to mono Vorbis, + "boze_piep" (the muisje squeak and the guh hurt sound, pitched);
  * the texts (nl + en_us = the same Dutch) and the base type in docs/wiki/vadsrijk_runtime.json (until the next runtime export).

Run from the project root:  python tools/features/vadsrijk_piepcape.py
"""
import json
import os
import random
import sys

from PIL import Image, ImageDraw

R = os.path.join("src", "main", "resources")
A = os.path.join(R, "assets", "guhs")
BRON_GELUID = os.path.join("..", "inspiration", "Guh pauw geluiden")

# the muisje's colours (tools/features/piep_modellen.py)
MUIS = (42, 34, 51)
MUIS_LICHT = (62, 52, 74)
CREME = (236, 228, 208)
CREME_SCHADUW = (214, 204, 182)
OOR = (92, 90, 98)
NEUS = (240, 142, 162)
POOT = (26, 22, 30)
DRAAD = (246, 176, 196)       # the pink stitching thread
NAAD = (22, 17, 27)           # the gap of a seam
SUEDE = (196, 160, 150)       # the back of the pelts (the lining)

S = 4                          # texture pixels per vanilla cape pixel


def _klem(c):
    return tuple(max(0, min(255, int(v))) for v in c) + (255,)


def _ruis(rng, c, n):
    return _klem([v + rng.uniform(-n, n) for v in c])


# ================================================================================================================ the cape
def _velletje(im, x0, y0, w, h, rng, omgekeerd=False):
    """One shed muisje coat, w x h px at (x0, y0): fleece with specks, the cream band, the ears and the nose at the head end."""
    for y in range(h):
        for x in range(w):
            c = MUIS_LICHT if rng.random() < 0.10 else MUIS
            im.putpixel((x0 + x, y0 + y), _ruis(rng, c, 9))
    # the fluffy cream band round the middle (ragged edges)
    mid = int(h * 0.55) if not omgekeerd else int(h * 0.45)
    for x in range(w):
        top = mid - 2 + rng.randint(-1, 0)
        bot = mid + 2 + rng.randint(0, 1)
        for y in range(top, bot):
            if 0 <= y < h:
                c = CREME_SCHADUW if y in (top, bot - 1) else CREME
                im.putpixel((x0 + x, y0 + y), _ruis(rng, c, 7))
    # the head end: two grey felt ears and the glossy pink nose (upside down: at the bottom)
    hy = 1 if not omgekeerd else h - 6
    for ex in (w // 2 - 8, w // 2 + 3):
        for dy in range(5):
            for dx in range(5):
                if (dx, dy) in ((0, 0), (4, 0), (0, 4), (4, 4)):
                    continue
                binnen = 1 <= dx <= 3 and 1 <= dy <= 3
                im.putpixel((x0 + ex + dx, y0 + hy + dy), _ruis(rng, (132, 128, 140) if binnen else OOR, 6))
        im.putpixel((x0 + ex + 2, y0 + hy + 2), _klem((214, 150, 168)))   # (the pink inside of the ear)
    ny = hy + 6 if not omgekeerd else hy - 3
    for dx in range(3):
        for dy in range(2):
            im.putpixel((x0 + w // 2 - 1 + dx, y0 + ny + dy), _klem(NEUS))
    im.putpixel((x0 + w // 2, y0 + ny), _klem((255, 214, 224)))   # (the shine)
    # the little tail end: two tiny dark feet at the other end
    fy = h - 3 if not omgekeerd else 1
    for fx in (3, w - 5):
        for dx in range(2):
            for dy in range(2):
                im.putpixel((x0 + fx + dx, y0 + fy + dy), _klem(POOT))


def _naad(im, x0, y0, x1, y1, rng, verticaal):
    """A seam: a dark gap with pink cross stitches every 4 px."""
    if verticaal:
        for y in range(y0, y1):
            im.putpixel((x0, y), _klem(NAAD))
        for y in range(y0 + 2, y1 - 1, 4):
            for dx in (-1, 0, 1):
                im.putpixel((x0 + dx, y), _ruis(rng, DRAAD, 8))
    else:
        for x in range(x0, x1):
            im.putpixel((x, y0), _klem(NAAD))
        for x in range(x0 + 2, x1 - 1, 4):
            for dy in (-1, 0, 1):
                im.putpixel((x, y0 + dy), _ruis(rng, DRAAD, 8))


def tex_cape():
    rng = random.Random("piepcape")
    im = Image.new("RGBA", (64 * S, 32 * S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # edges (top, bottom, sides) and everything around: dark fleece
    d.rectangle([0, 0, 22 * S - 1, 17 * S - 1], fill=_klem(MUIS))
    for y in range(17 * S):
        for x in range(22 * S):
            if rng.random() < 0.12:
                im.putpixel((x, y), _ruis(rng, MUIS_LICHT, 6))
    # the outside (1,1)-(11,17) = 40 x 64 px: 2 x 3 pelts
    ox, oy, ow, oh = 1 * S, 1 * S, 10 * S, 16 * S
    kolommen = [(0, 20), (20, 20)]
    rijen = [(0, 21), (21, 22), (43, 21)]
    omgekeerd = {(1, 0), (0, 1), (1, 2)}   # (patchwork: not every coat the same way up)
    for ri, (ry, rh) in enumerate(rijen):
        for ki, (kx, kw) in enumerate(kolommen):
            _velletje(im, ox + kx, oy + ry, kw, rh, rng, (ki, ri) in omgekeerd)
    _naad(im, ox + 20, oy, 0, oy + oh, rng, True)
    for ry, _rh in rijen[1:]:
        _naad(im, ox, oy + ry, ox + ow, 0, rng, False)
    # the hem: a ragged cream fluff border at the bottom, stitched edges at the sides
    for x in range(ow):
        for y in range(oh - 3 - rng.randint(0, 1), oh):
            im.putpixel((ox + x, oy + y), _ruis(rng, CREME, 8))
    for y in range(oy, oy + oh, 5):
        im.putpixel((ox, y), _ruis(rng, DRAAD, 8))
        im.putpixel((ox + ow - 1, y), _ruis(rng, DRAAD, 8))
    # the inside (12,1)-(22,17): the suede back of the pelts, faint seams, a little "P" label (Graaf Piepvel's own)
    ix, iy, iw, ih = 12 * S, 1 * S, 10 * S, 16 * S
    for y in range(ih):
        for x in range(iw):
            im.putpixel((ix + x, iy + y), _ruis(rng, SUEDE, 7))
    for y in range(ih):
        im.putpixel((ix + 20, iy + y), _klem((168, 132, 124)))
    for yy in (21, 43):
        for x in range(iw):
            im.putpixel((ix + x, iy + yy), _klem((168, 132, 124)))
    lx, ly = ix + 14, iy + 4
    d.rectangle([lx, ly, lx + 11, ly + 8], fill=_klem(CREME))
    d.rectangle([lx, ly, lx + 11, ly + 8], outline=_klem(DRAAD))
    for px, py in [(4, 2), (4, 3), (4, 4), (4, 5), (4, 6), (5, 2), (6, 2), (7, 3), (6, 4), (5, 4)]:
        im.putpixel((lx + px, ly + py), _klem((168, 40, 70)))
    return im


# ================================================================================================================ the icon
def tex_icoon():
    rng = random.Random("piepcape_icoon")
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(2, 15):
        half = 3 + (y - 2) * 4 // 12
        for x in range(8 - half - 1, 8 + half + 1):
            c = MUIS_LICHT if rng.random() < 0.15 else MUIS
            im.putpixel((x, y), _ruis(rng, c, 8))
    for y in range(2, 15):   # outline
        half = 3 + (y - 2) * 4 // 12
        im.putpixel((8 - half - 1, y), _klem(POOT))
        im.putpixel((8 + half, y), _klem(POOT))
    for x in range(2, 14):
        im.putpixel((x, 14), _ruis(rng, CREME, 6))   # the fluff hem
    for x in range(3, 13):
        im.putpixel((x, 8), _ruis(rng, CREME, 6))   # the cream band
        if 4 <= x <= 11:
            im.putpixel((x, 9), _ruis(rng, CREME_SCHADUW, 6))
    for y in range(3, 14, 2):
        im.putpixel((8, y), _klem(DRAAD))   # the seam
    for ex in (5, 10):   # the felt ears
        im.putpixel((ex, 4), _klem(OOR))
        im.putpixel((ex + 1, 4), _klem(OOR))
        im.putpixel((ex, 5), _klem((120, 118, 126)))
    im.putpixel((6, 6), _klem(NEUS))
    im.putpixel((11, 6), _klem(NEUS))
    for x in range(5, 11):   # the collar ribbon (pink)
        im.putpixel((x, 1), _klem(NEUS))
    im.putpixel((7, 2), _klem((214, 112, 132)))
    im.putpixel((8, 2), _klem((214, 112, 132)))
    return im


# ================================================================================================================ the brows
def tex_wenkbrauwen():
    """512x512, transparent; two thick angry brows slanting down to the nose, over the top of the eyes (the guh face UV)."""
    im = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    kleur = (34, 18, 26, 255)
    # the face is (0,196)-(56,240); the eyes are about x 1..23 and 33..56, y 198..220
    d.polygon([(0, 196), (27, 203), (27, 208), (0, 201)], fill=kleur)
    d.polygon([(55, 196), (29, 203), (29, 208), (55, 201)], fill=kleur)
    # the top of the eye under the brow squeezed shut a bit (a frown)
    d.polygon([(1, 200), (26, 208), (24, 210), (2, 203)], fill=(60, 34, 46, 255))
    d.polygon([(55, 200), (30, 208), (32, 210), (54, 203)], fill=(60, 34, 46, 255))
    return im


# ================================================================================================================ sounds
GELUIDEN = {"piepcape_pauw_alarm": "beste_pauw_geluid.ogg", "piepcape_pauw_antwoord1": "nog_een_pauw_geluid.ogg",
            "piepcape_pauw_antwoord2": "pauw_geluid_secondary.ogg"}
SOUNDS = {
    "piepcape.pauw_alarm": ["guhs:piepcape_pauw_alarm"],
    "piepcape.pauw_antwoord": ["guhs:piepcape_pauw_antwoord1", "guhs:piepcape_pauw_antwoord2"],
    "piepcape.boze_piep": [{"name": f"guhs:piep_ambient{i}", "pitch": 0.72} for i in range(1, 6)]
                                   + [{"name": "guhs:guh_hurt1", "pitch": 1.25, "volume": 0.8}, {"name": "guhs:guh_hurt2", "pitch": 1.25, "volume": 0.8}],
}


def geluiden():
    sys.path.insert(0, "tools")
    try:
        import import_sound
    except ImportError as e:
        print(f"vadsrijk_piepcape: no sound tools ({e}): the .ogg files stay as they are")
        return
    for naam, bron in GELUIDEN.items():
        pad = os.path.join(BRON_GELUID, bron)
        if os.path.exists(pad):
            import_sound.convert(pad, naam)
        elif not os.path.exists(os.path.join(A, "sounds", naam + ".ogg")):
            print(f"vadsrijk_piepcape: missing {pad}")


def patch_sounds():
    p = os.path.join(A, "sounds.json")
    data = json.load(open(p, encoding="utf-8"))
    for event, namen in SOUNDS.items():
        data[event] = {"sounds": namen, "subtitle": f"subtitles.guhs.{event}"}
    _w(p, data)


# ================================================================================================================ texts
def teksten():
    return {
        "item.guhs.vr_z3_baas_piepcape": "Piepcape",
        "vadsrijk.loot.z3baas_piepcape": "Piepcape",
        "vadsrijk.loot.z3baas_piepcape.flavour.0": "\"Van de fijnste afgeschudde wintervachtjes!\" - Graaf Piepvel. De muisjes vinden hem minder fijn. De guhs ook.",
        "vadsrijk.bazen.effect.z3baas_piepcape": "Geen stats, puur een grapje. Maar elke guh, Blub en Schilly ruikt de pieppiepmuisje-velletjes... en wordt BOOS.",
        "vadsrijk.kleding.ding.kaap.piepcape": "Piepcape",
        "vadsrijk.kleding.ding.kaap.piepcape.bron": "Versla Graaf Piepvel in de Pelszaal (zone 3). Pas op: guhs worden er BOOS van!",
        "vadsrijk.piepcape.gekregen": "Graaf Piepvel laat zijn reservecape vallen: de Piepcape! Gemaakt van pieppiepmuisje-velletjes. Geen stats, puur een "
                                      "grapje... maar guhs vinden hem NIET grappig. Doe hem aan in je cape-vak, of thuis als look in je Garderobe (O).",
        "vadsrijk.piepcape.boos": "%s: ..... BOOS! PIEPPIEP!!!!!",
        "vadsrijk.bazenboek.drop.cape": "Cape: %s",
        "vadsrijk.economie.smid.grapje": "Daar valt niks aan te verbeteren: dat is een grapje!",
        "subtitles.guhs.piepcape.pauw_alarm": "Guh slaat pauwalarm",
        "subtitles.guhs.piepcape.pauw_antwoord": "Guhs roepen het pauwalarm door",
        "subtitles.guhs.piepcape.boze_piep": "Boze piep!",
    }


# ================================================================================================================ files
def _w(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def item():
    _w(os.path.join(A, "items", "vr_z3_baas_piepcape.json"), {"model": {"type": "minecraft:model", "model": "guhs:item/vr_z3_baas_piepcape"}})
    _w(os.path.join(A, "models", "item", "vr_z3_baas_piepcape.json"),
       {"parent": "minecraft:item/generated", "textures": {"layer0": "guhs:item/vr_z3_baas_piepcape"}})


def wiki_runtime():
    """The base type in the runtime export (the next WikiExport writes the same entry itself)."""
    p = os.path.join("docs", "wiki", "vadsrijk_runtime.json")
    if not os.path.exists(p):
        return
    raw = open(p, encoding="utf-8").read()
    d = json.loads(raw)
    bt = [b for b in d.get("basistypes", []) if b.get("id") != "z3baas_piepcape"]
    nul = {str(lv): {} for lv in (1, 10, 20, 30, 40, 50)}
    bt.append({"id": "z3baas_piepcape", "item": "guhs:vr_z3_baas_piepcape", "slot": "cape", "soort": "cape", "element": "geen", "flavours": 1,
               "per_level": nul})
    d["basistypes"] = bt
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(d, indent=2, ensure_ascii=True))


def bouw():
    cape = tex_cape()
    for pad in (os.path.join(A, "textures", "vadsrijk", "zichtbaar", "cape_piepcape.png"),
                os.path.join(A, "textures", "vadsrijk", "kleding", "kaap_piepcape.png")):
        os.makedirs(os.path.dirname(pad), exist_ok=True)
        cape.save(pad)
    tex_icoon().save(os.path.join(A, "textures", "item", "vr_z3_baas_piepcape.png"))
    tex_wenkbrauwen().save(os.path.join(A, "textures", "entity", "guh_boos_wenkbrauwen.png"))
    item()
    patch_sounds()


def build(h):
    bouw()
    for k, v in teksten().items():
        h.lang(k, v, v)    # make_v2.lang(key, en, nl): en_us gets the same Dutch


def _direct():
    bouw()
    geluiden()
    wiki_runtime()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(teksten())
        _w(p, data)
    print(f"vadsrijk_piepcape: cape (256x128), icon, angry brows, {len(SOUNDS)} sound events, {len(teksten())} texts")


if __name__ == "__main__":
    _direct()
