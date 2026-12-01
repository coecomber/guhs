"""
Zone 9, slice spelen: the 60 chess puzzles of the giant board in Guhland.

  python tools/vadsrijk/zone9/schaakkeur.py            check data/guhs/vadsrijk_z9/schaak.json (exit 1 when a puzzle is wrong)
  python tools/vadsrijk/zone9/schaakkeur.py maak [n]   make the puzzles again (own little solver, seeded; takes a while)

Rules of a puzzle (checked here AND by the gametest Z9SchaakGameTests, which has its own rules in Java):
  * white moves; mate in 1 (puzzles 1..30) or mate in 2 (31..60); exactly ONE first move does it, and for mate in 2 no mate in 1 exists;
  * nobody takes anything in the solution ("wie op je vakje komt, krijgt een hand"): not the key, not the answer, not the mate;
  * mate in 2: black's stored answer is a legal move without a capture after which exactly one move mates;
  * puzzle 1: Pietje (a pawn) steps to the other side and gives mate (a pawn that arrives becomes a queen; no other promotions).
  * no castling, no en passant; a pawn never stands on row 1 or 8.

A position is a list of "<piece><square>" with white pieces in capitals (K Q R B N P) and black ones in small letters.
"""
import json
import os
import random
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
UIT = os.path.abspath(os.path.join(HIER, "..", "..", "..", "src", "main", "resources", "data", "guhs", "vadsrijk_z9", "schaak.json"))
KNIGHT = [(1, 2), (2, 1), (-1, 2), (-2, 1), (1, -2), (2, -1), (-1, -2), (-2, -1)]
KING = [(1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (1, -1), (-1, 1), (-1, -1)]
RECHT, SCHUIN = KING[:4], KING[4:]
LIJN = {"R": RECHT, "B": SCHUIN, "Q": KING}


def vak(s):
    return (ord(s[0]) - 97) + 8 * (int(s[1]) - 1)


def naam(v):
    return chr(97 + v % 8) + str(v // 8 + 1)


def stralen(v, richtingen):
    uit = []
    for dx, dy in richtingen:
        x, y, r = v % 8 + dx, v // 8 + dy, []
        while 0 <= x < 8 and 0 <= y < 8:
            r.append(x + 8 * y)
            x, y = x + dx, y + dy
        uit.append(r)
    return uit


def sprongen(v, lijst):
    return [v % 8 + dx + 8 * (v // 8 + dy) for dx, dy in lijst if 0 <= v % 8 + dx < 8 and 0 <= v // 8 + dy < 8]


STRAAL = {k: [stralen(v, d) for v in range(64)] for k, d in LIJN.items()}
PAARD = [sprongen(v, KNIGHT) for v in range(64)]
KONING = [sprongen(v, KING) for v in range(64)]


def bord(stukken):
    b = [None] * 64
    for s in stukken:
        b[vak(s[1:])] = s[0]
    return b


def aangevallen(b, v, wit):
    """Is square v attacked by white (wit) / black?"""
    q, r, l, n, k, p = ("QRBNKP" if wit else "qrbnkp")
    for u in PAARD[v]:
        if b[u] == n:
            return True
    for u in KONING[v]:
        if b[u] == k:
            return True
    x, y = v % 8, v // 8 + (-1 if wit else 1)
    if 0 <= y < 8:
        if x > 0 and b[x - 1 + 8 * y] == p or x < 7 and b[x + 1 + 8 * y] == p:
            return True
    for st, a in ((STRAAL["R"][v], r), (STRAAL["B"][v], l)):
        for straal in st:
            for u in straal:
                s = b[u]
                if s:
                    if s == a or s == q:
                        return True
                    break
    return False


def pseudo(b, wit):
    for v in range(64):
        s = b[v]
        if not s or s.isupper() != wit:
            continue
        t = s.upper()
        if t == "P":
            d = 8 if wit else -8
            u = v + d
            if 0 <= u < 64 and not b[u]:
                yield v, u
                if v // 8 == (1 if wit else 6) and not b[u + d]:
                    yield v, u + d
            for dx in (-1, 1):
                if 0 <= v % 8 + dx < 8 and 0 <= u + dx < 64 and b[u + dx] and b[u + dx].isupper() != wit:
                    yield v, u + dx
        elif t in "NK":
            for u in (PAARD if t == "N" else KONING)[v]:
                if not b[u] or b[u].isupper() != wit:
                    yield v, u
        else:
            for straal in STRAAL[t][v]:
                for u in straal:
                    if b[u]:
                        if b[u].isupper() != wit:
                            yield v, u
                        break
                    yield v, u


def doe(b, z):
    c = b[:]
    s = c[z[0]]
    c[z[0]] = None
    if s == "P" and z[1] >= 56:
        s = "Q"
    if s == "p" and z[1] < 8:
        s = "q"
    c[z[1]] = s
    return c


def legaal(b, wit):
    for z in pseudo(b, wit):
        c = doe(b, z)
        if not aangevallen(c, c.index("K" if wit else "k"), not wit):
            yield z, c


def schaak(b, wit):
    """Is white (wit) / black in check?"""
    return aangevallen(b, b.index("K" if wit else "k"), not wit)


def mat(b):
    """Is black mated?"""
    return schaak(b, False) and next(legaal(b, False), None) is None


def mat1(b, genoeg=99):
    uit = []
    for z, c in legaal(b, True):
        if schaak(c, False) and mat(c):
            uit.append(z)
            if len(uit) >= genoeg:
                break
    return uit


def mat2(b, genoeg=99):
    """All first moves after which black has at least one move and every one of them is mated."""
    uit = []
    for z, c in legaal(b, True):
        antw = list(legaal(c, False))
        if antw and all(mat1(d, 1) for _, d in antw):
            uit.append(z)
            if len(uit) >= genoeg:
                break
    return uit


def slaat(b, z):
    return b[z[1]] is not None


def tekst(z):
    return naam(z[0]) + naam(z[1])


def oplossing(b, n):
    """The stored solution of a good puzzle, or None."""
    if b.count("K") != 1 or b.count("k") != 1 or schaak(b, False) or schaak(b, True):
        return None
    if any(b[v] in ("P", "p") for v in list(range(8)) + list(range(56, 64)) if b[v]):
        return None
    een = mat1(b, 2)
    if n == 1:
        if len(een) != 1 or slaat(b, een[0]):
            return None
        return {"zet": tekst(een[0])}
    if een:
        return None
    twee = mat2(b, 2)
    if len(twee) != 1 or slaat(b, twee[0]):
        return None
    c = doe(b, twee[0])
    beste = None
    for a, d in legaal(c, False):
        if slaat(c, a):
            continue
        m = mat1(d)
        if len(m) == 1 and not slaat(d, m[0]):
            w = (0 if c[a[0]] == "k" else 1, tekst(a))     # (rather a move of another piece than the king: shows the idea)
            if beste is None or w > beste[0]:
                beste = (w, {"zet": tekst(twee[0]), "antwoord": tekst(a), "mat": tekst(m[0])})
    return beste[1] if beste else None


def keur(p):
    fout = []
    b = bord(p["stukken"])
    if len([s for s in b if s]) != len(p["stukken"]):
        fout.append("two pieces on one square")
    o = oplossing(b, p["n"])
    if o is None:
        fout.append("not a good puzzle")
    else:
        for k in ("zet", "antwoord", "mat"):
            if o.get(k) != p.get(k):
                fout.append("%s: %s, solver says %s" % (k, p.get(k), o.get(k)))
    if p["nr"] == 1:
        z = p["zet"]
        if b[vak(z[:2])] != "P" or z[3] != "8":
            fout.append("puzzle 1 is not Pietje's step to the other side")
    return fout


# ---- making -----------------------------------------------------------------------------------------------------------------------
WIT1 = ["QR", "QB", "QN", "RR", "RB", "RN", "BN", "QP", "RP", "RRN", "QBN", "RBN", "QPP", "RBP", "NNR", "BBR", "BBN", "RNP", "QR", "BBQ"]
WIT2 = ["Q", "QN", "QB", "RR", "RB", "RN", "QP", "RBN", "RNP", "BBN", "QR", "RRP", "QNP", "RBP"]
ZWART1 = ["pp", "ppp", "pppr", "ppn", "ppb", "rpp", "pnp", "prn", "ppbn", "p", "pr"]
ZWART2 = ["p", "pp", "ppp", "pn", "pb", "ppn", "pr", "ppb", ""]


def plaats(r, wit, zwart, promotie=False):
    vakken = list(range(64))
    kz = r.choice([v for v in vakken if v // 8 == 7 or v % 8 in (0, 7) or r.random() < .12])
    b = [None] * 64
    b[kz] = "k"
    vrij = [v for v in vakken if v != kz and v not in KONING[kz]]
    b[r.choice([v for v in vrij if abs(v % 8 - kz % 8) < 6])] = "K"
    for s in zwart:
        kand = [v for v in vakken if not b[v] and (s != "p" or 8 <= v < 56) and abs(v % 8 - kz % 8) < 3 and abs(v // 8 - kz // 8) < 3]
        if not kand:
            return None
        b[r.choice(kand)] = s
    for s in wit:
        kand = [v for v in vakken if not b[v] and (s != "P" or 8 <= v < 56)]
        if s == "P" and promotie:
            kand = [v for v in kand if v // 8 == 6]
        if not kand:
            return None
        b[r.choice(kand)] = s
    return b


def stukken(b):
    orde = "KQRBNPkqrbnp"
    return sorted((b[v] + naam(v) for v in range(64) if b[v]), key=lambda s: (orde.index(s[0]), s[1:]))


def maak(aantal=60):
    r = random.Random(90914)
    uit, gezien, tel = [], set(), {}
    while len(uit) < aantal:
        nr = len(uit) + 1
        n = 1 if nr <= aantal // 2 else 2
        if nr == 1:
            b = plaats(r, "PR", r.choice(["pp", "pr", "p"]), True)
        else:
            b = plaats(r, r.choice(WIT1 if n == 1 else WIT2), r.choice(ZWART1 if n == 1 else ZWART2))
        if b is None or schaak(b, False) or schaak(b, True):
            continue
        o = oplossing(b, n)
        if o is None:
            continue
        if nr == 1 and not (b[vak(o["zet"][:2])] == "P" and o["zet"][3] == "8"):
            continue
        st = stukken(b)
        s = b[vak(o["zet"][:2])] + o["zet"][2:]             # piece + where it goes: variety
        soort = (n, b[vak(o["zet"][:2])])
        if s in gezien or tel.get(soort, 0) >= (9 if n == 1 else 11):
            continue
        # every white piece must matter: without it the puzzle is not solved by the same move
        nodig = True
        for v in range(64):
            if b[v] and b[v] in "QRBN":
                c = b[:]
                c[v] = None
                if naam(v) != o["zet"][:2] and oplossing(c, n) == o:
                    nodig = False
                    break
        if not nodig:
            continue
        gezien.add(s)
        tel[soort] = tel.get(soort, 0) + 1
        uit.append(dict(nr=nr, n=n, stukken=st, **o))
        print(nr, n, " ".join(st), o, flush=True)
    os.makedirs(os.path.dirname(UIT), exist_ok=True)
    with open(UIT, "w", encoding="utf-8", newline="\n") as f:
        f.write("[\n" + ",\n".join("  " + json.dumps(p) for p in uit) + "\n]\n")


def main():
    if len(sys.argv) > 1 and sys.argv[1] == "maak":
        maak(int(sys.argv[2]) if len(sys.argv) > 2 else 60)
    with open(UIT, encoding="utf-8") as f:
        lijst = json.load(f)
    fout = 0
    if [p["nr"] for p in lijst] != list(range(1, len(lijst) + 1)) or len({tuple(p["stukken"]) for p in lijst}) != len(lijst):
        print("numbers or positions are not unique")
        fout += 1
    for p in lijst:
        for m in keur(p):
            print("puzzle", p["nr"], m)
            fout += 1
    print("schaakkeur:", len(lijst), "puzzles,", "all good" if not fout else "%d WRONG" % fout)
    sys.exit(1 if fout else 0)


if __name__ == "__main__":
    main()
