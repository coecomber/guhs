"""1.11.6 "Vindbaar", zone 6: the small 3D models of the quest finds (items guhs:vr_z6_vondst_*; only shown by vondst/client/VondstClient,
see data/guhs/vadsrijk/vondsten/z6.json). Writes items/, models/item/ and textures/item/ for all of them.
Display: "ground" = full size with the model's floor on the spot (VondstClient doubles it and lifts it 0.25), "fixed" = full size around
the spot (on a wall, hanging). Models are symmetric front/back, so it never matters which side faces the wall.
Run from the project root:  python tools/vadsrijk/zone6/vondst6.py
"""
import json
import os
import random

from PIL import Image

A = os.path.join("src", "main", "resources", "assets", "guhs")
DISPLAY = {"ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
           "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}}


def hexk(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def tex(naam, f):
    """f(x, y, rnd) -> hex colour of that pixel"""
    r = random.Random(naam)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), hexk(f(x, y, r)) + (255,))
    d = os.path.join(A, "textures", "item")
    os.makedirs(d, exist_ok=True)
    im.save(os.path.join(d, f"vr_z6_vondst_{naam}.png"))


def kies(*k):
    return lambda x, y, r: r.choice(k)


STER = {(7, 3), (8, 3), (7, 4), (8, 4), (6, 5), (7, 5), (8, 5), (9, 5), (3, 6), (4, 6), (5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (10, 6), (11, 6), (12, 6),
        (5, 7), (6, 7), (7, 7), (8, 7), (9, 7), (10, 7), (6, 8), (7, 8), (8, 8), (9, 8), (5, 9), (6, 9), (9, 9), (10, 9), (5, 10), (10, 10)}


def texturen():
    tex("zijde", lambda x, y, r: r.choice(("FFFFFF", "F4F1FA")) if (x + 2 * y) % 5 else "DCD6EA")
    tex("draad", kies("F4F1FA", "E6E0F2"))
    tex("kwast", lambda x, y, r: ("9A5AE0", "7E44C4", "B47AF2", "8A4FD2")[x % 4] if r.random() > 0.12 else "C892FF")
    tex("goud", lambda x, y, r: r.choice(("F2C14A", "E0A935", "FFD76A")) if y % 4 else "C48A24")
    tex("dadel", lambda x, y, r: r.choice(("6E3B1C", "83481F", "5A2E16", "9A5A2A")))
    tex("riet", lambda x, y, r: ("C9974F" if (x // 2 + y // 2) % 2 else "A87636") if r.random() > 0.1 else "E0B36A")
    tex("pot", lambda x, y, r: r.choice(("D98A4A", "C9783A", "E29A5C")) if not 6 <= y <= 9 else r.choice(("FFE9B0", "FFF2CC")))
    tex("honing", kies("FFB62E", "FFC850", "F0A018"))
    tex("jute", lambda x, y, r: r.choice(("E4D3AC", "D8C598", "EFE0BC")) if (x + y) % 3 else "CDB884")
    tex("meel", kies("FFFFFF", "F6F2EA", "FBF8F2"))
    tex("rood", lambda x, y, r: r.choice(("D9483F", "CC3D36", "E2574D")) if 0 < y < 15 else "A82E2A")
    # the mail slot: a dark slit and a white letter sticking out
    tex("gleuf", lambda x, y, r: "3A1512" if y == 5 and 3 <= x <= 12 else "FFFFFF" if 6 <= y <= 9 and 5 <= x <= 10 and (x + y) % 9
        else "E8E2D8" if 6 <= y <= 9 and 5 <= x <= 10 else r.choice(("D9483F", "CC3D36", "E2574D")))
    tex("kreeft", lambda x, y, r: r.choice(("FF8FA8", "F47C98", "FFA6B8")) if y % 5 else "E0647F")
    tex("oog", kies("2A1A22", "3A2630"))
    tex("steen", kies("C9A88A", "BD9A7C", "D4B698"))
    tex("rune", lambda x, y, r: "5AA6FF" if (x, y) in STER else "7FBCFF" if y in (12, 13) and 3 <= x <= 12 and (x * 3 + y) % 4 else
        r.choice(("C9A88A", "BD9A7C", "D4B698")))


def doos(a, b, t, **per):
    z = {s: {"texture": "#" + per.get(s, t)} for s in ("north", "south", "east", "west", "up", "down")}
    if "voor" in per:
        z["north"] = {"texture": "#" + per["voor"], "uv": [0, 0, 16, 16]}
        z["south"] = {"texture": "#" + per["voor"], "uv": [0, 0, 16, 16]}
    return {"from": a, "to": b, "faces": z}


MODEL = {
    "cocon": [doos([5.5, 2, 5.5], [10.5, 12, 10.5], "zijde"), doos([5, 4, 5], [11, 10, 11], "zijde"), doos([6.5, 1, 6.5], [9.5, 13.5, 9.5], "zijde"),
              doos([7.6, 13.5, 7.6], [8.4, 16, 8.4], "draad")],
    "kwastje": [doos([7, 13, 7], [9, 16, 9], "goud"), doos([6, 10, 6], [10, 13, 10], "goud"), doos([5.5, 3, 5.5], [10.5, 10, 10.5], "kwast"),
                doos([5, 0, 5], [11, 4, 11], "kwast")],
    "dadels": [doos([3, 0, 3], [13, 6, 4], "riet"), doos([3, 0, 12], [13, 6, 13], "riet"), doos([3, 0, 4], [4, 6, 12], "riet"),
               doos([12, 0, 4], [13, 6, 12], "riet"), doos([4, 0, 4], [12, 5.5, 12], "dadel"), doos([5, 5.5, 5], [8, 7, 8], "dadel"),
               doos([8.5, 5.5, 6], [11, 7, 10], "dadel"), doos([5.5, 5.5, 8.5], [8, 6.8, 11], "dadel"), doos([7.5, 6, 2.5], [8.5, 11, 3.5], "riet"),
               doos([7.5, 6, 12.5], [8.5, 11, 13.5], "riet"), doos([7.5, 11, 2.5], [8.5, 12, 13.5], "riet")],
    "honingpot": [doos([4, 0, 4], [12, 8, 12], "pot"), doos([3.5, 2, 3.5], [12.5, 6, 12.5], "pot"), doos([5, 8, 5], [11, 9, 11], "pot"),
                  doos([4.5, 9, 4.5], [11.5, 10, 11.5], "honing"), doos([11, 6, 6.5], [12.3, 10, 8], "honing")],
    "meelzak": [doos([3.5, 0, 4], [12.5, 8, 12], "jute"), doos([4, 8, 4.5], [12, 10, 11.5], "jute"), doos([6, 10, 6], [10, 11, 10], "jute"),
                doos([5, 11, 5], [11, 13, 11], "jute"), doos([5.5, 12.5, 5.5], [10.5, 13.5, 10.5], "meel")],
    "brievenbus": [doos([4, 3, 6], [12, 12, 10], "rood", voor="gleuf"), doos([3.5, 12, 5.5], [12.5, 13.5, 10.5], "rood"),
                   doos([12, 8, 7.5], [13, 13, 8.5], "goud"), doos([4.5, 2, 6.5], [11.5, 3, 9.5], "goud")],
    "zoutkreeft": [doos([5, 1, 4], [11, 4, 10], "kreeft"), doos([5.5, 1, 10], [10.5, 3.5, 12.5], "kreeft"), doos([6, 1, 12.5], [10, 3, 14.5], "kreeft"),
                   doos([4.5, 0.8, 14.5], [11.5, 2, 16], "kreeft"), doos([2.5, 1, 2], [4.5, 3, 6], "kreeft"), doos([11.5, 1, 2], [13.5, 3, 6], "kreeft"),
                   doos([1.5, 1, 0], [5, 4, 2.5], "kreeft"), doos([11, 1, 0], [14.5, 4, 2.5], "kreeft"), doos([5.6, 4, 3.6], [7, 5.4, 5], "oog"),
                   doos([9, 4, 3.6], [10.4, 5.4, 5], "oog"), doos([3.5, 0, 7], [12.5, 1.2, 8], "kreeft"), doos([3.5, 0, 9], [12.5, 1.2, 10], "kreeft")],
    "tablet": [doos([2, 1, 7], [14, 14, 9], "steen", voor="rune"), doos([3, 14, 7], [13, 15, 9], "steen"), doos([2.5, 0, 6.5], [13.5, 1, 9.5], "steen")],
}


def schrijf(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def main():
    texturen()
    for n, el in MODEL.items():
        namen = sorted({f["texture"][1:] for e in el for f in e["faces"].values()})
        t = {k: f"guhs:item/vr_z6_vondst_{k}" for k in namen}
        schrijf(os.path.join(A, "models", "item", f"vr_z6_vondst_{n}.json"),
                {"parent": "minecraft:block/block", "textures": {"particle": t[namen[0]], **t}, "elements": el, "display": DISPLAY})
    # the rubber duck is the bathroom duck of the dream land
    schrijf(os.path.join(A, "models", "item", "vr_z6_vondst_badeendje.json"),
            {"parent": "guhs:block/droom_badspulletje_badeend", "display": DISPLAY})
    for n in [*MODEL, "badeendje"]:
        schrijf(os.path.join(A, "items", f"vr_z6_vondst_{n}.json"), {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_z6_vondst_{n}"}})
    print("vondst6:", len(MODEL) + 1, "models")


if __name__ == "__main__":
    main()
