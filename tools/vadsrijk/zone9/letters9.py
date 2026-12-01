"""Zone 9: bladtekst.txt (every box of the two pages: side, row, begin, end, words; the line breaks of RENDERS_SPROOKJES version 2) and
letters9.json (the rows of letter blocks). Run ONCE, on the pc with Georgia:

    python letters9.py maak        renders-sprookjes' arithmetic (z9tekst + boek2.tekst) -> bladtekst.txt
    python letters9.py             bladtekst.txt -> letters9.json, with the counts (28 + 25 boxes, 19,499 letter blocks)

A normal build only reads letters9.json (no font needed). Never let the text be broken into lines again.
"""
import json
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
TXT, JSON = os.path.join(HIER, "bladtekst.txt"), os.path.join(HIER, "letters9.json")
CX, CZ, PB, PH = 5940, -1250, 285, 215
B = PB - 60
XL = {"L": -PB + 16, "R": 44}
KRINGEN = {"L": [(-158, -114, 30), (-238, 164, 36), (-153, -8, 47), (-134, 107, 38), (-232, 38, 30), (-229, -63, 31), (-29, 98, 24), (-29, 122, 24), (-31, 110, 27)],
           "R": [(231, -134, 36), (234, 119, 34), (132, -12, 33), (226, 9, 46), (144, -115, 34), (150, 69, 30)]}
KOPPEN = [("r was eens", CX - PB + 86, CZ - PH + 10, 31, False), ("Het einde", CX + 52, CZ - PH + 8, 23, True), ("is zoek", CX + 66, CZ - PH + 34, 23, True),
          ("En ze leefden", CX + 56, CZ + PH - 50, 20, True), ("nog lang en", CX + 66, CZ + PH - 26, 20, True)]


def maak():
    sys.path.insert(0, os.path.abspath(os.path.join(HIER, "..", "..", "..", "..", "renders-sprookjes", "_bron")))
    import z9tekst as ZT
    r = ["# the text of the two pages: side row-y begin end | words   (RENDERS_SPROOKJES version 2; do not re-break)"]
    for k, t in (("L", ZT.LINKS), ("R", ZT.RECHTS)):
        u, over, leeg = ZT.vul(ZT.vakjes(-1 if k == "L" else 1, KRINGEN[k]), t)
        assert not over and not leeg
        r += ["%s %d %r %r | %s" % (k, y, float(a), float(b), " ".join(w)) for (y, a, b, w) in u]
    for (t, x, z, n, c) in KOPPEN:
        r.append("K %d %d %d %d | %s" % (x, z, n, c, t))
    open(TXT, "w", encoding="utf-8", newline="").write("\n".join(r) + "\n")


def lees():
    vak, kop = [], []
    for r in open(TXT, encoding="utf-8").read().split("\n"):
        if not r or r[0] == "#":
            continue
        a, t = r.split(" | ")
        a = a.split(" ")
        if a[0] == "K":
            kop.append((t, int(a[1]), int(a[2]), int(a[3]), a[4] == "1"))
        else:
            vak.append((a[0], int(a[1]), float(a[2]), float(a[3]), t.split(" ")))
    return vak, kop


def reken():
    from PIL import Image, ImageDraw, ImageFont
    L = np.zeros((2 * PB, 2 * PH), bool)

    def stempel(m, x0, z0):
        for (j, i) in np.argwhere(m):
            a, b = int(x0 - (CX - PB)) + i, int(z0 - (CZ - PH)) + j
            if 0 <= a < 2 * PB and 0 <= b < 2 * PH:
                L[a, b] = True
    vak, kop = lees()
    f = ImageFont.truetype("C:/Windows/Fonts/georgia.ttf", 13)
    for k in ("L", "R"):
        im = Image.new("L", (B + 4, 2 * PH), 0)
        d = ImageDraw.Draw(im)
        for (kk, y, a, b, w) in vak:
            if kk != k:
                continue
            tot = sum(f.getlength(q) for q in w)
            gat, sp = (b - a - tot) / max(1, len(w) - 1), f.getlength(" ")
            if len(w) > 1 and gat > sp * 2.4:
                gat = sp * 1.3
            x = a
            for q in w:
                d.text((round(x), y), q, font=f, fill=255)
                x += f.getlength(q) + gat
        m = np.asarray(im) > 96
        stempel(m | np.roll(np.asarray(im) > 150, 1, 1), CX + XL[k], CZ - PH)
    gewoon = int(L.sum())
    for (t, x, z, n, c) in kop:
        fo = ImageFont.truetype("C:/Windows/Fonts/" + ("georgiaz.ttf" if c else "georgiab.ttf"), n)
        im = Image.new("L", (int(fo.getlength(t)) + 8, int(n * 1.4)), 0)
        ImageDraw.Draw(im).text((2, 0), t, font=fo, fill=255)
        stempel(np.asarray(im) > 118, x, z)
    rijen = {}
    for j in range(2 * PH):
        q = np.nonzero(np.diff(np.r_[0, L[:, j].astype(int), 0]))[0].reshape(-1, 2)
        if len(q):
            rijen[str(j + CZ - PH)] = [[int(a) + CX - PB, int(b - a)] for a, b in q]
    n = {k: sum(v[0] == k for v in vak) for k in "LR"}
    print("vakjes links %d rechts %d, letterblokken %d (gewone regels %d)" % (n["L"], n["R"], L.sum(), gewoon))
    assert n == {"L": 28, "R": 25} and L.sum() == 19499
    json.dump({"aantal": int(L.sum()), "gewoon": gewoon, "rijen": rijen}, open(JSON, "w", newline=""), separators=(",", ":"))


if __name__ == "__main__":
    if "maak" in sys.argv:
        maak()
    reken()
