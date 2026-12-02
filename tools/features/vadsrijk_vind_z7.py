"""
1.11.6 "Vindbaar", zone 7: the 3D quest objects of Vadswatt (Z7VerhaalRegistry.VONDST_ITEMS, client-only item displays of
vondst.VondstClient): hats, posters, letters, scrap, sheet music, zeppelin parts, ... Writes only models/item/vr_z7_vd_*.json,
items/vr_z7_vd_*.json and textures/item/vadsrijk/vondst/z7_*.png. Which object stands where: data/guhs/vadsrijk/vondsten/z7.json
(by hand).

Every model has a "ground" display of half size (VondstClient draws ground objects at twice the scale) with its floor at y 0.
Standalone (from the project root): python tools/features/vadsrijk_vind_z7.py
"""
import json
import os
import random

from PIL import Image, ImageDraw

A = os.path.join("src", "main", "resources", "assets", "guhs")
TEX = os.path.join(A, "textures", "item", "vadsrijk", "vondst")

# material -> base colour
MAT = dict(koper=(201, 112, 72), koper_licht=(232, 156, 108), patina=(92, 168, 140), messing=(232, 190, 98), goud=(250, 214, 92),
           staal=(120, 124, 140), staal_donker=(70, 72, 88), grauw=(128, 128, 142), grauw_licht=(168, 168, 182), zwart=(44, 42, 54),
           vilt=(74, 70, 88), roze=(255, 150, 196), rood=(206, 70, 78), papier=(244, 236, 214), papier_schaduw=(222, 208, 178),
           hout=(110, 74, 50), hout_licht=(150, 106, 72), wit=(248, 246, 240), leer=(140, 88, 56), blauw=(110, 170, 226))
# 3x5 pixel letters (N: 4x5)
LET = {"S": "111100111001111", "T": "111010010010010", "I": "111010010010111", "L": "100100100100111", "N": "10011101101110011001",
       "E": "111100110100111"}


def tegel(kleur, seed):
    """A 16x16 tile: flat colour, soft noise, a lighter top-left and a darker bottom-right edge."""
    r = random.Random(seed)
    im = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            f = 1 + r.choice((-0.05, -0.02, 0, 0, 0.02, 0.04)) + (0.07 if x == 0 or y == 0 else 0) - (0.09 if x == 15 or y == 15 else 0)
            im.putpixel((x, y), tuple(max(0, min(255, int(c * f))) for c in kleur))
    return im


def schrift(d, x, y, woord, kleur, s):
    for ch in woord:
        w = len(LET[ch]) // 5
        for i, b in enumerate(LET[ch]):
            if b == "1":
                px, py = x + (i % w) * s, y + (i // w) * s
                d.rectangle((px, py, px + s - 1, py + s - 1), fill=kleur)
        x += (w + 1) * s


def poster():
    """36x48 px "STIL IS SNEL" with Wijsneus' pointing finger."""
    im = tegel((204, 202, 208), 5).resize((36, 48), 0)
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 35, 47), outline=(96, 94, 110))
    g, z, inkt = (110, 108, 126), (70, 68, 84), (52, 48, 66)
    d.rectangle((6, 4, 11, 13), fill=z)          # cuff
    d.rectangle((12, 4, 20, 13), fill=g)         # hand
    d.rectangle((21, 5, 30, 7), fill=g)          # the pointing finger
    d.line((14, 10, 20, 10), fill=z)
    d.line((14, 12, 20, 12), fill=z)
    schrift(d, 3, 16, "STIL", inkt, 2)
    schrift(d, 11, 26, "IS", (170, 60, 78), 2)
    schrift(d, 2, 36, "SNEL", inkt, 2)
    return im


def brief(grauw=False):
    im = tegel((150, 150, 164) if grauw else (246, 238, 216), 9).resize((30, 20), 0)
    d = ImageDraw.Draw(im)
    rand = (104, 104, 120) if grauw else (196, 178, 140)
    d.rectangle((0, 0, 29, 19), outline=rand)
    d.line((0, 0, 14, 10), fill=rand)
    d.line((29, 0, 15, 10), fill=rand)
    d.ellipse((12, 7, 17, 12), fill=(60, 58, 74) if grauw else (214, 72, 92))
    return im


def bladmuziek():
    im = tegel((250, 244, 226), 3).resize((24, 32), 0)
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 23, 31), outline=(206, 190, 152))
    for b in (4, 14, 24):
        for k in range(3):
            d.line((2, b + 2 * k, 21, b + 2 * k), fill=(176, 160, 150))
    for x, y in ((4, 5), (9, 4), (14, 6), (19, 4), (5, 15), (11, 17), (17, 14), (4, 26), (10, 24), (16, 27)):
        d.rectangle((x, y, x + 1, y + 1), fill=(236, 96, 160))
        d.line((x + 1, y - 3, x + 1, y), fill=(236, 96, 160))
    return im


PLAAT = {"poster": poster, "brief": brief, "grauwe_brief": lambda: brief(True), "bladmuziek": bladmuziek}


class Model:
    """Boxes of one material each (a 16x16 tile in the 64x64 top of the sheet), some faces with a picture (from row 64)."""

    def __init__(self, naam, plaat=None):
        self.naam, self.mats, self.el = naam, [], []
        self.img = PLAAT[plaat]() if plaat else None
        self.hoog = 128 if plaat else 64

    def doos(self, mat, x1, y1, z1, x2, y2, z2, rot=None, plaat=()):
        """plaat: the faces (north/south/...) that show the picture; rot: (axis, angle, origin)."""
        if mat not in self.mats:
            self.mats.append(mat)
        i = self.mats.index(mat)
        s = 64 / self.hoog
        u0, v0 = (i % 4) * 4, (i // 4) * 4 * s
        dx, dy, dz = x2 - x1, y2 - y1, z2 - z1
        faces = {}
        for f, (w, h) in {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}.items():
            if f in plaat:
                uv = [0, 8, self.img.width / 4, 8 + self.img.height / 8]
            else:
                uv = [u0, v0, u0 + min(16, max(1, w)) / 4, v0 + min(16, max(1, h)) / 4 * s]
            faces[f] = {"uv": uv, "texture": "#t"}
        e = {"from": [x1, y1, z1], "to": [x2, y2, z2], "faces": faces}
        if rot:
            e["rotation"] = {"origin": list(rot[2]), "axis": rot[0], "angle": rot[1]}
        self.el.append(e)
        return self

    def schrijf(self):
        assert len(self.mats) <= 16
        vel = Image.new("RGBA", (64, self.hoog), (0, 0, 0, 0))
        for i, m in enumerate(self.mats):
            vel.paste(tegel(MAT[m], sum(map(ord, m))), ((i % 4) * 16, (i // 4) * 16))
        if self.img:
            vel.paste(self.img, (0, 64))
        os.makedirs(TEX, exist_ok=True)
        vel.save(os.path.join(TEX, f"z7_{self.naam}.png"))
        t = f"guhs:item/vadsrijk/vondst/z7_{self.naam}"
        _json(os.path.join(A, "models", "item", f"vr_z7_vd_{self.naam}.json"), {
            "textures": {"t": t, "particle": t}, "elements": self.el,
            "display": {"ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
                        "gui": {"rotation": [30, 225, 0], "scale": [0.7, 0.7, 0.7]},
                        "thirdperson_righthand": {"translation": [0, 2.5, 0], "scale": [0.4, 0.4, 0.4]},
                        "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.5, 0.5, 0.5]}}})
        _json(os.path.join(A, "items", f"vr_z7_vd_{self.naam}.json"),
              {"model": {"type": "minecraft:model", "model": f"guhs:item/vr_z7_vd_{self.naam}"}})


def _json(pad, obj):
    os.makedirs(os.path.dirname(pad), exist_ok=True)
    with open(pad, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def modellen():
    M = []

    def m(naam, plaat=None):
        x = Model(naam, plaat)
        M.append(x)
        return x

    ns = ("north", "south")
    # a top hat with a pink band and a brass buckle
    x = m("hoed")
    x.doos("vilt", 2, 0, 2, 14, 1.2, 14).doos("vilt", 4.5, 1.2, 4.5, 11.5, 9, 11.5).doos("roze", 4.3, 1.4, 4.3, 11.7, 3.2, 11.7)
    x.doos("zwart", 5, 9, 5, 11, 9.3, 11).doos("messing", 7, 1.5, 4, 9, 3, 4.4)
    # posters: on a wall (centred on the point), on a board
    m("poster", "poster").doos("grauw_licht", 2, 0, 7.8, 14, 16, 8.2, plaat=ns)
    x = m("aanplakbord", "poster")
    x.doos("hout", 3.6, 0, 7.4, 4.4, 13.6, 8.6).doos("hout", 11.6, 0, 7.4, 12.4, 13.6, 8.6).doos("hout_licht", 4, 4, 7.6, 12, 13.4, 8.4)
    x.doos("grauw_licht", 4.8, 4.2, 7.45, 11.2, 13, 8.55, plaat=ns)
    x.doos("hout", 3, 0, 6.4, 5, 0.6, 9.6).doos("hout", 11, 0, 6.4, 13, 0.6, 9.6).doos("patina", 3.2, 13.4, 7, 12.8, 14, 9)
    # letters
    for n, mat, mat2 in (("brief", "papier", "papier_schaduw"), ("grauwe_brief", "grauw", "grauw_licht")):
        x = m(n, n)
        x.doos(mat, 2, 0.6, 7.7, 14, 8.6, 8.3, rot=("x", 22.5, (8, 0.6, 8)), plaat=ns)
        x.doos(mat2, 1.5, 0, 8.6, 13, 0.5, 15).doos(mat, 3, 0.5, 9.4, 14, 1, 15.4)
    # sheet music
    x = m("bladmuziek", "bladmuziek")
    x.doos("papier", 3, 0.4, 7.8, 13, 13.4, 8.2, rot=("x", 22.5, (8, 0.4, 8)), plaat=ns).doos("papier_schaduw", 2, 0, 2.5, 12, 0.4, 10.5)
    # copper and gold scrap
    x = m("schroot")
    x.doos("koper", 2, 0, 3, 8, 3, 8).doos("goud", 8.5, 0, 2.5, 13, 2, 6.5).doos("koper_licht", 4, 0, 8.5, 12, 2.4, 13)
    x.doos("patina", 9, 0, 6.8, 14, 3.6, 10, rot=("y", 22.5, (11, 0, 8))).doos("koper", 5, 2.4, 5, 10, 5, 10, rot=("y", -22.5, (8, 3, 8)))
    x.doos("goud", 6.5, 5, 6, 9.5, 6.4, 9).doos("staal", 3, 3, 4, 4.2, 8, 5.2, rot=("z", 22.5, (3, 3, 4)))
    # the zeppelin's parts
    x = m("propeller")
    x.doos("messing", 6.5, 6.5, 6.5, 9.5, 9.5, 10).doos("roze", 7.2, 7.2, 5.4, 8.8, 8.8, 6.5).doos("koper", 7, 9.5, 7.4, 9, 15.5, 8.2)
    x.doos("koper", 7, 0.5, 7.4, 9, 6.5, 8.2).doos("koper_licht", 9.5, 7, 7.4, 15.5, 9, 8.2).doos("koper_licht", 0.5, 7, 7.4, 6.5, 9, 8.2)
    x.doos("staal", 7.4, 0, 9, 8.6, 7, 10)
    x = m("stuurklep")
    x.doos("patina", 3, 2, 7.5, 12, 13, 8.5).doos("koper", 12, 1, 7.2, 13.2, 14, 8.8).doos("koper", 2.4, 1.6, 7.2, 12, 2.4, 8.8)
    x.doos("messing", 5, 5, 7.2, 10, 6, 8.8).doos("messing", 5, 9, 7.2, 10, 10, 8.8).doos("staal", 12, 0, 6, 14, 1, 10)
    x.doos("staal", 4, 0, 6.5, 6, 2, 9.5)
    x = m("fluitje")
    x.doos("messing", 6, 0, 6, 10, 1, 10).doos("messing", 6.6, 1, 6.6, 9.4, 7, 9.4).doos("koper", 6, 7, 6, 10, 8, 10)
    x.doos("goud", 6.5, 8, 6.5, 9.5, 12, 9.5).doos("roze", 7.2, 12, 7.2, 8.8, 13.4, 8.8).doos("zwart", 6.5, 4, 6.4, 9.5, 5, 6.7)
    x.doos("staal", 9.4, 2, 7.5, 12.5, 3, 8.5)
    x = m("theepot")
    x.doos("roze", 4, 0.8, 4, 12, 7, 12).doos("wit", 4.8, 0, 4.8, 11.2, 0.8, 11.2).doos("wit", 5, 7, 5, 11, 8, 11)
    x.doos("goud", 7.2, 8, 7.2, 8.8, 9.6, 8.8).doos("roze", 12, 3, 7.2, 14.5, 4.6, 8.8).doos("roze", 14, 4.6, 7.2, 15.4, 7.6, 8.8)
    x.doos("goud", 1.4, 2, 7.4, 2.4, 6.4, 8.6).doos("goud", 2.4, 5.4, 7.4, 4, 6.4, 8.6).doos("goud", 2.4, 2, 7.4, 4, 3, 8.6)
    # the melting kettle, a tool box, the flying suit
    x = m("mengketel")
    x.doos("staal_donker", 2, 2, 2, 14, 4, 14).doos("staal_donker", 2, 4, 2, 4, 12, 14).doos("staal_donker", 12, 4, 2, 14, 12, 14)
    x.doos("staal_donker", 4, 4, 2, 12, 12, 4).doos("staal_donker", 4, 4, 12, 12, 12, 14).doos("goud", 4, 4, 4, 12, 10, 12)
    x.doos("koper", 1.5, 11, 1.5, 14.5, 12.5, 4).doos("koper", 1.5, 11, 12, 14.5, 12.5, 14.5).doos("koper", 1.5, 11, 4, 4, 12.5, 12)
    x.doos("koper", 12, 11, 4, 14.5, 12.5, 12)
    for a, b in ((3, 3), (11, 3), (3, 11), (11, 11)):
        x.doos("zwart", a, 0, b, a + 2, 2, b + 2)
    x = m("gereedschap")
    x.doos("rood", 2, 0, 4, 14, 6, 12).doos("staal", 1.8, 5.4, 3.8, 14.2, 6.2, 12.2).doos("leer", 4, 6.2, 7.4, 5, 9.5, 8.6)
    x.doos("leer", 11, 6.2, 7.4, 12, 9.5, 8.6).doos("leer", 4, 9, 7.4, 12, 10, 8.6).doos("messing", 7, 3, 3.6, 9, 5, 4)
    x = m("vliegpak")
    x.doos("hout", 7.4, 0, 7.4, 8.6, 12, 8.6).doos("hout", 5, 0, 5, 11, 0.6, 11).doos("leer", 5.5, 6, 6.8, 10.5, 11.5, 9.4)
    x.doos("messing", 6.2, 7, 9.4, 9.8, 11, 11).doos("zwart", 7, 8, 6.4, 9, 10, 6.8)
    x.doos("koper", 10.5, 8, 8.6, 15.5, 11.5, 9.2, rot=("z", 22.5, (10.5, 9, 9))).doos("koper", 0.5, 8, 8.6, 5.5, 11.5, 9.2, rot=("z", -22.5, (5.5, 9, 9)))
    x.doos("koper_licht", 10.5, 5.5, 8.7, 14, 8, 9.1).doos("koper_licht", 2, 5.5, 8.7, 5.5, 8, 9.1)
    x.doos("roze", 6.4, 12, 6.4, 9.6, 14.6, 9.6).doos("blauw", 6.6, 12.8, 6.1, 9.4, 14, 6.4)
    return M


def main():
    for x in modellen():
        x.schrijf()
    print("vadsrijk_vind_z7:", len(modellen()), "objects")


if __name__ == "__main__":
    main()
