"""
Contact sheet of the zone-9 clothes and deco (slice spullen): a small software render of the JSON models themselves (same space and the same
transform as KledingLaag / Z9KlerenLaag). Run from the project root: python tools/vadsrijk/zone9/spullenblad.py <output folder>
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

A = os.path.join("src", "main", "resources", "assets", "guhs")
_T = {}
LICHT = {"up": 1.0, "down": 0.55, "north": 0.86, "south": 0.86, "east": 0.72, "west": 0.72}


def textuur(ref):
    if ref not in _T:
        _T[ref] = np.asarray(Image.open(os.path.join(A, "textures", ref.split(":")[1] + ".png")).convert("RGBA"))
    return _T[ref]


def hoeken(d, f, t):
    """P00, P10, P01 of a face (u to the right, v down, seen from outside)."""
    (a, b, c), (x, y, z) = f, t
    return {"north": ((x, y, c), (a, y, c), (x, b, c)), "south": ((a, y, z), (x, y, z), (a, b, z)), "west": ((a, y, c), (a, y, z), (a, b, c)),
            "east": ((x, y, z), (x, y, c), (x, b, z)), "up": ((a, y, c), (x, y, c), (a, y, z)), "down": ((a, b, z), (x, b, z), (a, b, c))}[d]


def draai(p, as_, g, o):
    p = np.array(p, float) - o
    c, s = math.cos(math.radians(g)), math.sin(math.radians(g))
    x, y, z = p
    if as_ == "x":
        y, z = y * c - z * s, y * s + z * c
    elif as_ == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return np.array([x, y, z]) + o


def vlakken(model, plaats=lambda p: p):
    """[(P00, P10, P01, pixels, uv, light)] of a model json path."""
    uit = []
    m = json.load(open(os.path.join(A, "models", model + ".json"), encoding="utf-8"))
    while "elements" not in m:
        ouder = m["parent"].split(":")[1]
        if ouder == "block/cube_all":
            t = m["textures"]["all"]
            m = {"textures": {"all": t}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {k: {"uv": [0, 0, 16, 16], "texture": "#all"} for k in LICHT}}]}
            break
        m = json.load(open(os.path.join(A, "models", ouder + ".json"), encoding="utf-8"))
    for e in m["elements"]:
        r = e.get("rotation")
        for k, f in e["faces"].items():
            pts = [np.array(q, float) for q in hoeken(k, e["from"], e["to"])]
            if r:
                pts = [draai(q, r["axis"], r["angle"], np.array(r["origin"], float)) for q in pts]
            uit.append((*[np.array(plaats(q), float) for q in pts], textuur(m["textures"][f["texture"][1:]]), f["uv"], LICHT[k]))
    return uit


def kubus(f, t, kleur):
    return [(*[np.array(q, float) for q in hoeken(k, f, t)], np.full((1, 1, 4), (*kleur, 255), np.uint8), [0, 0, 16, 16], LICHT[k]) for k in LICHT]


def render(faces, yaw, pitch, w, h, schaal, midden, achter=(238, 234, 244)):
    """Orthographic, 2x supersampled."""
    ss = 2
    W, H, sc = w * ss, h * ss, schaal * ss
    beeld = np.zeros((H, W, 3), float) + np.array(achter, float)
    diep = np.full((H, W), -1e9)
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def proj(p):
        x, y, z = p - midden
        x, z = x * cy - z * sy, x * sy + z * cy
        # the camera looks along +z (north faces are seen): right = -x
        yy = y * cp - (-z) * sp * 1.0
        zz = (-z) * cp + y * sp
        return np.array([W / 2 - x * sc, H / 2 - yy * sc, zz])
    for p0, p1, p2, tex, uv, l in faces:
        a, b, c = proj(p0), proj(p1), proj(p2)
        u, v = b - a, c - a
        det = u[0] * v[1] - u[1] * v[0]
        if abs(det) < 1e-6:
            continue
        pts = np.array([a, b, c, b + c - a])
        x0, x1 = max(0, int(pts[:, 0].min())), min(W, int(pts[:, 0].max()) + 2)
        y0, y1 = max(0, int(pts[:, 1].min())), min(H, int(pts[:, 1].max()) + 2)
        if x0 >= x1 or y0 >= y1:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
        dx, dy = gx - a[0], gy - a[1]
        s = (dx * v[1] - dy * v[0]) / det
        t = (dy * u[0] - dx * u[1]) / det
        bin_ = (s >= 0) & (s < 1) & (t >= 0) & (t < 1)
        z = a[2] + s * u[2] + t * v[2]
        bin_ &= z > diep[y0:y1, x0:x1]
        if not bin_.any():
            continue
        th, tw = tex.shape[:2]
        px = np.clip(((uv[0] + (uv[2] - uv[0]) * s) / 16 * tw).astype(int), 0, tw - 1)
        py = np.clip(((uv[1] + (uv[3] - uv[1]) * t) / 16 * th).astype(int), 0, th - 1)
        kl = tex[py, px]
        bin_ &= kl[..., 3] > 25
        diep[y0:y1, x0:x1][bin_] = z[bin_]
        beeld[y0:y1, x0:x1][bin_] = kl[..., :3][bin_] * l
    im = Image.fromarray(np.clip(beeld, 0, 255).astype(np.uint8))
    return im.resize((w, h), Image.LANCZOS)


HUID, HAAR, TRUI, BROEK = (198, 152, 122), (74, 52, 36), (46, 150, 150), (62, 62, 140)


def speler():
    """World px: feet at y 0, x mirrored like the item space of the layer (item x 8 = the middle), front = low z."""
    f = kubus([4, 24, 4], [12, 32, 12], HUID) + kubus([3.8, 29, 3.8], [12.2, 32.2, 12.2], HAAR)
    f += kubus([4, 12, 6], [12, 24, 10], TRUI) + kubus([4, 0.02, 6], [7.95, 12, 10], BROEK) + kubus([8.05, 0.02, 6], [12, 12, 10], BROEK)
    f += kubus([0, 12, 6], [3.95, 24, 10], HUID) + kubus([12.05, 12, 6], [16, 24, 10], HUID)
    f += kubus([5.6, 27.4, 3.9], [6.8, 28.6, 4], (250, 250, 250)) + kubus([9.2, 27.4, 3.9], [10.4, 28.6, 4], (250, 250, 250))
    f += kubus([6.2, 27.4, 3.85], [6.8, 28.6, 4], (60, 60, 150)) + kubus([9.2, 27.4, 3.85], [9.8, 28.6, 4], (60, 60, 150))
    return f


def op(dx, dy):
    return lambda p: (p[0] + dx, p[1] + dy, p[2])


# the head's item space: y 0 = world 24; body: y 0 = the neck = world 24; legs: y 0 = the hip = 12, the leg's own middle at x 8 -+ 1.9
M = "item/vr_z9_spullen/"
PAKKEN = [(n, [(M + "hoofd_" + n, op(0, 24))]) for n in ("staartlint", "slaapmuts", "guhbinhoed", "rodekap", "papierenkroon", "snavel")]
PAKKEN += [("muiltje (een voet)", [(M + "muiltje", op(1.9, 12))]), ("linkerlaarzen", [(M + "linkerlaars_r", op(1.9, 12)), (M + "linkerlaars_l", op(-1.9, 12))]),
           ("onderbroek", [(M + "onderbroek_band", op(0, 24)), (M + "onderbroek_l", op(-1.9, 12)), (M + "onderbroek_r", op(1.9, 12))]),
           ("naamkaartje", [(M + "naamkaartje", op(0, 24))]), ("zwanenvleugels dicht", [(M + "zwanenvleugels_dicht", op(0, 24))]),
           ("zwanenvleugels open", [(M + "zwanenvleugels_open", op(0, 24))])]


def letter(n=16):
    try:
        return ImageFont.truetype("arial.ttf", n)
    except OSError:
        return ImageFont.load_default()


def blad_kleren(uit):
    w, h = 250, 330
    im = Image.new("RGB", (w * 6, (h + 26) * 4), (250, 248, 252))
    d = ImageDraw.Draw(im)
    for i, (n, delen) in enumerate(PAKKEN):
        f = speler()
        for mod, pl in delen:
            f += vlakken(mod, pl)
        laag = any(q in n for q in ("muiltje", "laarzen", "onderbroek"))
        hoog = n in ("staartlint", "slaapmuts", "guhbinhoed", "rodekap", "papierenkroon", "snavel")
        mid = np.array([8, 7.0 if laag else 29.5 if hoog else 18, 8], float)
        sc = 13 if laag else 13 if hoog else 8.2
        if n == "naamkaartje":
            mid, sc = np.array([8, 19, 8], float), 13
        voor = render(f, 28, 16, w, h, sc, mid)
        achter = render(f, 205, 16, w, h, sc, mid)
        x, y = (i % 6) * w, (i // 6) * 2 * (h + 26)
        im.paste(voor, (x, y + 24))
        im.paste(achter, (x, y + h + 26 + 2))
        d.text((x + 6, y + 4), n, font=letter(), fill=(70, 30, 70))
    im.save(os.path.join(uit, "kleren.png"))


def facing(n, g, dx=0, dy=0, dz=0):
    def f(p):
        x, y, z = p[0] - 8, p[1], p[2] - 8
        for _ in range(g // 90):
            x, z = -z, x
        return (x + 8 + dx, y + dy, z + 8 + dz)
    return vlakken("block/z9sier/" + n, f)


def blad_sier(uit, sier):
    w, h = 230, 230
    kol = 7
    rijen = (len(sier) + kol - 1) // kol
    im = Image.new("RGB", (w * kol, (h + 26) * rijen), (250, 248, 252))
    d = ImageDraw.Draw(im)
    for i, (n, (naam, _)) in enumerate(sier.items()):
        f = []
        if n in ("wafelmuur", "peperkoekmuur", "kaasmuur"):
            for x in (0, 16):
                for y in (0, 16):
                    f += facing(n, 0, x, y)
            mid, sc = np.array([16, 16, 8], float), 4.2
        elif n == "staarttouw":
            f = facing(n, 0) + facing(n, 0, 0, 16)
            mid, sc = np.array([8, 16, 8], float), 5
        elif n == "gouden_draad":
            f = facing(n + "_kern", 0) + facing(n + "_arm", 0) + facing(n + "_arm", 180) + facing(n + "_kern", 0, 0, 0, 16) + facing(n + "_arm", 0, 0, 0, 16) + facing(n + "_arm", 90, 0, 0, 16)
            f += facing(n + "_item", 0, 18, 0, 0)
            mid, sc = np.array([16, 8, 12], float), 4.2
        elif n == "leeslint":
            f = facing("leeslint_punt", 0) + facing("leeslint_half", 180)
            for z in (16, 32):
                f += facing("leeslint_half", 0, 0, 0, z) + facing("leeslint_half" if z < 32 else "leeslint_punt", 180, 0, 0, z)
            mid, sc = np.array([8, 0, 24], float), 4
        elif n == "kaftgordijn":
            f = facing(n, 0) + facing(n + "_zoom", 0) + facing(n, 0, 0, 16) + facing(n + "_roe", 0, 0, 16) + facing(n, 0, 16) + facing(n + "_zoom", 0, 16) + facing(n, 0, 16, 16) + facing(n + "_roe", 0, 16, 16)
            mid, sc = np.array([16, 16, 8], float), 4.2
        else:
            f = facing(n, 0)
            mid, sc = np.array([8, 8, 8], float), 8.6
            if n == "zakdoek":
                mid, sc = np.array([8, 0, 8], float), 4.6
            if n == "inktpotlamp":
                mid, sc = np.array([8, 10, 8], float), 7.6
        x, y = (i % kol) * w, (i // kol) * (h + 26)
        im.paste(render(f, 28, 24, w, h, sc, mid), (x, y + 24))
        d.text((x + 4, y + 4), naam, font=letter(14), fill=(70, 30, 70))
    im.save(os.path.join(uit, "sier.png"))


if __name__ == "__main__":
    uit = sys.argv[1]
    os.makedirs(uit, exist_ok=True)
    sys.path.insert(0, os.path.join("tools", "features"))
    import vadsrijk_z9spullen
    blad_kleren(uit)
    blad_sier(uit, vadsrijk_z9spullen.SIER)
