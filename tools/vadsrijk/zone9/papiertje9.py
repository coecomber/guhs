"""Zone 9: textures, models, block states, item, loot and names of guhs:vr_z9_papiertje (Java: zone9/wereld/Z9Papiertje).
python tools/vadsrijk/zone9/papiertje9.py   (from anywhere, idempotent)"""
import json
import math
import os

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
A = os.path.join(RES, "assets", "guhs")
TEX = os.path.join(A, "textures", "block", "z9", "papiertje")
T = "guhs:block/z9/papiertje/"
BLOEM = {"roze": (244, 160, 180), "geel": (250, 206, 110), "blauw": (150, 196, 240), "lila": (200, 170, 236), "wit": (250, 246, 236)}
SOORTEN = ["vel", "vel_tekst", "prop", "vliegtuigje", "paperclip", "punaise_rood", "punaise_blauw"] + ["bloem_" + k for k in BLOEM] + ["bootje", "potlood_rood", "potlood_blauw"]


def _r(x, y, s=0):
    h = (x * 374761393 + y * 668265263 + s * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65536.0


def tex(naam, fn):
    os.makedirs(TEX, exist_ok=True)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = fn(x, y)
            im.putpixel((x, y), tuple(int(max(0, min(255, q))) for q in c) if len(c) == 4 else tuple(int(max(0, min(255, q))) for q in c) + (255,))
    im.save(os.path.join(TEX, naam + ".png"))


def kl(c, f):
    return tuple(q * f for q in c)


def texturen():
    P = (250, 244, 226)
    tex("papier", lambda x, y: kl(P, .96 + .05 * _r(x // 2, y, 3)))
    tex("tekst", lambda x, y: kl((72, 70, 120), 1) if y % 3 == 1 and 1 < x < 14 and _r(x, y, 8) > .28 else kl(P, .96 + .05 * _r(x // 2, y, 3)))
    tex("prop", lambda x, y: kl(P, .80 + .22 * _r(x // 3 + (y // 2) % 2, y // 3, 5)))
    tex("metaal", lambda x, y: kl((150, 178, 224), .84 + .2 * _r(x, y, 6)))
    tex("potlood_rood", lambda x, y: kl((214, 70, 70), (.9, 1.04, .84)[(y // 3) % 3]))
    tex("potlood_blauw", lambda x, y: kl((70, 130, 200), (.9, 1.04, .84)[(y // 3) % 3]))
    tex("hout", lambda x, y: kl((236, 206, 160), .9 + .12 * _r(x, y // 2, 7)))
    tex("punt", lambda x, y: (60, 56, 64))
    tex("gum", lambda x, y: kl((240, 140, 160), .94 + .08 * _r(x, y, 2)))
    tex("rood", lambda x, y: kl((214, 60, 70), .9 + .14 * _r(x, y, 9)))
    tex("blauw", lambda x, y: kl((70, 120, 210), .9 + .14 * _r(x, y, 9)))
    tex("steel", lambda x, y: kl((120, 170, 96), .9 + .14 * _r(x, y, 4)))
    tex("hart", lambda x, y: kl((250, 206, 80), .9 + .14 * _r(x, y, 4)))
    for n, c in BLOEM.items():
        def f(x, y, c=c):                                                 # five folded petals seen from above
            dx, dy = x - 7.5, y - 7.5
            r, a = math.hypot(dx, dy), math.atan2(dy, dx)
            q = (a / (2 * math.pi) * 5) % 1
            if r > 4.6 + 2.9 * math.sin(q * math.pi) or r > 7.6:
                return (*c, 0)
            return kl(c, .86 + .18 * (q < .5) + .04 * _r(x, y, 1) - (.10 if r < 2.5 else 0))
        tex("bloem_" + n, f)


def doos(a, b, t, rot=None, alleen=None):
    e = {"from": list(a), "to": list(b), "faces": {k: {"texture": "#" + t} for k in (alleen or ("down", "up", "north", "south", "west", "east"))}}
    for k, q in e["faces"].items():                                       # a small piece shows a small piece of the texture
        w = [(b[0] - a[0]), (b[2] - a[2])] if k in ("down", "up") else [(b[0] - a[0] if k in ("north", "south") else b[2] - a[2]), b[1] - a[1]]
        q["uv"] = [0, 0, min(16, max(1, round(w[0], 2))), min(16, max(1, round(w[1], 2)))]
    if rot:
        e["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    return e


def blad(a, b, t, rot=None, vol=True):
    """Thin sheet, both sides."""
    e = doos(a, b, t, rot, ("up", "down"))
    e["shade"] = False                                                    # thin paper is never dark underneath
    if vol:
        for q in e["faces"].values():
            q["uv"] = [0, 0, 16, 16]
    return e


def modellen():
    m = {}
    for n, t in (("vel", "papier"), ("vel_tekst", "tekst")):
        m[n] = ({"a": t, "b": "papier"}, [blad((2, .25, 3), (11, .3, 13), "a"), blad((11, .25, 3), (14.4, .3, 13), "b", ([11, .25, 8], "z", 22.5), False),
                                         blad((.6, .25, 3), (2, .3, 13), "b", ([2, .25, 8], "z", -22.5), False)])
    m["prop"] = ({"a": "prop"}, [doos((5, 0, 5), (11, 5.6, 11), "a"), doos((4.4, .8, 5.6), (11.6, 4.8, 10.4), "a", ([8, 3, 8], "y", 22.5)),
                                 doos((5.4, .6, 4.6), (10.6, 5.0, 11.4), "a", ([8, 3, 8], "y", -22.5)), doos((5.8, 4.8, 6), (10, 6.6, 10), "a", ([8, 5, 8], "x", 22.5))])
    m["vliegtuigje"] = ({"a": "papier"}, [blad((1.5, 4.6, 1), (8, 4.65, 14), "a", ([8, 4.6, 8], "z", -22.5), False), blad((8, 4.6, 1), (14.5, 4.65, 14), "a", ([8, 4.6, 8], "z", 22.5), False),
                                         doos((7.7, 1.8, 0), (8.3, 4.6, 15), "a")])
    m["paperclip"] = ({"a": "metaal"}, [doos((4, .1, 2), (5, 1, 13), "a"), doos((11, .1, 3), (12, 1, 14), "a"), doos((4, .1, 13), (9.6, 1, 14), "a"), doos((6.4, .1, 2), (12, 1, 3), "a"),
                                       doos((8.6, .1, 5), (9.6, 1, 14), "a"), doos((6.4, .1, 2), (7.4, 1, 11), "a")])
    for n in ("rood", "blauw"):
        m["punaise_" + n] = ({"a": n, "b": "metaal"}, [doos((7.6, 0, 7.6), (8.4, 4, 8.4), "b"), doos((4.8, 4, 4.8), (11.2, 5.4, 11.2), "a"), doos((6.4, 5.4, 6.4), (9.6, 9, 9.6), "a"),
                                                      doos((5.6, 9, 5.6), (10.4, 10.2, 10.4), "a")])
        m["potlood_" + n] = ({"a": "potlood_" + n, "h": "hout", "p": "punt", "g": "gum", "b": "metaal"},
                             [doos((2, .2, 6.8), (12, 2.6, 9.2), "a"), doos((1, .2, 6.8), (2, 2.6, 9.2), "b"), doos((-.6, .3, 6.9), (1, 2.5, 9.1), "g"),
                              doos((12, .6, 7.2), (13.8, 2.2, 8.8), "h"), doos((13.8, 1, 7.6), (15, 1.8, 8.4), "p")])
    for n in BLOEM:
        m["bloem_" + n] = ({"a": "bloem_" + n, "s": "steel", "h": "hart"},
                           [doos((7.6, 0, 7.6), (8.4, 8.6, 8.4), "s"), blad((1.5, 8.6, 1.5), (14.5, 8.65, 14.5), "a"), blad((3, 9.5, 3), (13, 9.55, 13), "a", ([8, 9.5, 8], "y", 45)),
                            doos((7, 9.4, 7), (9, 10.4, 9), "h"), blad((8.4, 3.2, 6.6), (11.6, 3.25, 9.4), "s", ([8.4, 3.2, 8], "z", 22.5), False)])
    m["bootje"] = ({"a": "papier"}, [doos((3, .2, 5.2), (13, .5, 10.8), "a"), blad((3, .4, 4.6), (13, .45, 8), "a", ([8, .4, 5.4], "x", 45), False),
                                     doos((2, .2, 4.4), (14, 3.4, 4.9), "a", ([8, .2, 4.6], "x", -22.5)), doos((2, .2, 11.1), (14, 3.4, 11.6), "a", ([8, .2, 11.4], "x", 22.5)),
                                     doos((1.4, .2, 5), (2, 3.6, 11), "a", ([2, .2, 8], "z", 22.5)), doos((14, .2, 5), (14.6, 3.6, 11), "a", ([14, .2, 8], "z", -22.5)),
                                     doos((4.4, .5, 7.8), (11.6, 4.4, 8.2), "a"), doos((5.8, 4.4, 7.8), (10.2, 6.6, 8.2), "a"), doos((7, 6.6, 7.8), (9, 8.6, 8.2), "a")])
    return m


def w(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=1)
        f.write("\n")


def main():
    texturen()
    M = modellen()
    assert set(M) == set(SOORTEN)
    var = {}
    for s, (t, el) in M.items():
        for laag in (False, True):
            naam = s + ("_laag" if laag else "")
            e2 = json.loads(json.dumps(el))
            if laag:
                for e in e2:
                    e["from"][1] -= 8
                    e["to"][1] -= 8
                    if "rotation" in e:
                        e["rotation"]["origin"][1] -= 8
            for e in e2:
                for k in ("from", "to"):
                    e[k] = [round(q, 3) for q in e[k]]
            w(os.path.join(A, "models", "block", "z9", "papiertje", naam + ".json"),
              {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": dict({k: T + v for k, v in t.items()}, particle=T + "papier"), "elements": e2})
            for r, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
                q = {"model": "guhs:block/z9/papiertje/" + naam}
                if y:
                    q["y"] = y
                var["facing=%s,laag=%s,soort=%s" % (r, str(laag).lower(), s)] = q
    w(os.path.join(A, "blockstates", "vr_z9_papiertje.json"), {"variants": var})
    w(os.path.join(A, "items", "vr_z9_papiertje.json"), {"model": {"type": "minecraft:model", "model": "guhs:item/vr_z9_papiertje"}})
    w(os.path.join(A, "models", "item", "vr_z9_papiertje.json"), {"parent": "guhs:block/z9/papiertje/vliegtuigje"})
    w(os.path.join(RES, "data", "guhs", "loot_table", "blocks", "vr_z9_papiertje.json"),
      {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "guhs:vr_z9_papiertje"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", taal + ".json")
        s = open(p, encoding="utf-8", newline="").read()
        if '"block.guhs.vr_z9_papiertje"' not in s:
            anker = '  "block.guhs.vr_z9_papiergras"'
            assert anker in s
            s = s.replace(anker, '  "block.guhs.vr_z9_papiertje": "Los papiertje",\n' + anker, 1)
            json.loads(s)
            open(p, "w", encoding="utf-8", newline="").write(s)
    print(len(var), "standen")


if __name__ == "__main__":
    main()
