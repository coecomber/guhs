"""The concept renderer (renders-*/_bron: mountkit, mcrender) turns a bone or box X * Y * Z, GeckoLib turns it Z * Y * X (its loader negates x and
y; measured in GeckoLib 5.5.2 with its own loader and matrices: GeoCube.rotate, RenderUtil.prepMatrixForBone). A turn about ONE axis is the
same in both; about two or three it is another pose (a dragon's wing 124 degrees off). So: whatever comes from a concept model goes through
geo() exactly once, in the tool that READS the concept, right before it is written; files drawn by hand for GeckoLib never.

    geo(geometry)                 the rotations of all bones and cubes, concept order -> GeckoLib order (in place)
    anims(anims, bones)           animations written for the concept pose: the keys of bones whose rest turn is about more than one axis get
                                  what has to be ADDED to the new rest angles (GeckoLib adds angles); bones = those of the written geometry
    python tools/vadsrijk/geckodraai.py [--controle]     the source files without a generator (EENS), once each: geckodraai.json remembers them
"""
import hashlib
import json
import math
import os
import sys

import numpy as np

HIER = os.path.dirname(os.path.abspath(__file__))
GEDAAN = os.path.join(HIER, "geckodraai.json")
#: sources that were packed once from a concept and have no generator of their own
EENS = ["z8spelen_bron/draak.geo.json"]


def _assen(rot):
    x, y, z = (math.radians(v) for v in rot)
    cx, sx, cy, sy, cz, sz = math.cos(-x), math.sin(-x), math.cos(-y), math.sin(-y), math.cos(z), math.sin(z)
    return (np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]), np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]), np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]))


def m_concept(rot):
    x, y, z = _assen(rot)
    return x @ y @ z


def m_gecko(rot):
    x, y, z = _assen(rot)
    return z @ y @ x


def verschil(a, b):
    """The angle between two turns (degrees)."""
    return math.degrees(math.acos(max(-1.0, min(1.0, (np.trace(a @ b.T) - 1) / 2))))


def meer_assen(rot, eps=1e-6):
    return bool(rot) and sum(abs(v) > eps for v in rot) > 1


def _naar_gecko(m):
    b = -math.asin(max(-1.0, min(1.0, m[2, 0])))
    if abs(math.cos(b)) > 1e-6:
        a, c = math.atan2(m[2, 1], m[2, 2]), math.atan2(m[1, 0], m[0, 0])
    else:
        a, c = math.atan2(-m[1, 2], m[1, 1]), 0.0
    return [-math.degrees(a), -math.degrees(b), math.degrees(c)]


def zyx(rot):
    """The same turn in GeckoLib's order (a turn about one axis stays as it is)."""
    return _naar_gecko(m_concept(rot)) if meer_assen(rot) else list(rot)


def xyz(rot):
    """Back: GeckoLib's angles -> the concept's."""
    if not meer_assen(rot):
        return list(rot)
    m = m_gecko(rot)
    b = math.asin(max(-1.0, min(1.0, m[0, 2])))
    a, c = math.atan2(-m[1, 2], m[2, 2]), math.atan2(-m[0, 1], m[0, 0])
    return [-math.degrees(a), -math.degrees(b), math.degrees(c)]


def geo(g, cijfers=4):
    """g = one geometry ({"bones": [...]}) or a whole geo.json; rotations in place, concept order -> GeckoLib order. Call it ONCE."""
    for q in g["minecraft:geometry"] if "minecraft:geometry" in g else [g]:
        for b in q["bones"]:
            for d in [b] + b.get("cubes", []):
                if meer_assen(d.get("rotation")):
                    d["rotation"] = [round(v, cijfers) for v in zyx(d["rotation"])]
    return g


def _dichtst(rot, bij):
    """The angles of the same turn that are nearest to bij (no detours between keys)."""
    best = None
    for q in (rot, [rot[0] + 180, 180 - rot[1], rot[2] + 180]):
        q = [v + 360 * round((w - v) / 360) for v, w in zip(q, bij)]
        s = sum(abs(v - w) for v, w in zip(q, bij))
        if best is None or s < best[0]:
            best = (s, q)
    return best[1]


def anims(an, bones, cijfers=3, grens=10.0, meld=None, ook=None, gedeeld=("idle", "loop", "blij")):
    """an = {name: {"bones": {bone: {"rotation": {time: [x, y, z]}}}}}; bones = [{"name", "rotation"}] in GeckoLib order. Where the added angles
    give more than {grens} degrees another pose than the concept's sum, the keys are rewritten (not whole spins: those stay a turn about
    their own axis). ook = the bones of a second model that plays the animations named in {gedeeld} too: where its rest turn differs those
    keep their keys. Returns a new dict."""
    rust = {b["name"]: b["rotation"] for b in bones if meer_assen(b.get("rotation"))}
    uit = {}
    for naam, a in an.items():
        a2 = dict(a, bones=dict(a["bones"]))
        for bn, r in rust.items():
            if ook is not None and naam in gedeeld and next((b.get("rotation") for b in ook if b["name"] == bn), None) != r:
                continue
            k = a2["bones"].get(bn)
            if not k or not isinstance(k.get("rotation"), dict):
                continue
            keys = k["rotation"]
            if not all(isinstance(v, (list, tuple)) and len(v) == 3 for v in keys.values()) or any(max(map(abs, v)) >= 180 for v in keys.values()):
                continue
            c = xyz(r)
            fout = max(verschil(m_concept([c[i] + v[i] for i in range(3)]), m_gecko([r[i] + v[i] for i in range(3)])) for v in keys.values())
            if fout <= grens:
                continue
            nieuw, vorig = {}, list(r)
            for t in sorted(keys, key=float):
                doel = zyx([c[i] + keys[t][i] for i in range(3)])
                vorig = _dichtst(doel, vorig)
                nieuw[t] = [round(vorig[i] - r[i], cijfers) for i in range(3)]
            a2["bones"][bn] = dict(k, rotation=nieuw)
            if meld is not None:
                meld.append((naam, bn, round(fout)))
        uit[naam] = a2
    return uit


def _som(pad):
    with open(pad, "rb") as f:
        return hashlib.sha256(f.read().replace(b"\r\n", b"\n")).hexdigest()


def main(controle=False):
    gedaan = json.load(open(GEDAAN, encoding="utf-8")) if os.path.exists(GEDAAN) else {}
    for n in EENS:
        p = os.path.join(HIER, *n.split("/"))
        if n in gedaan:
            print(n, "already done" if _som(p) == gedaan[n] else "already done, but changed since: look by hand")
        elif controle:
            raise SystemExit(n + ": not turned yet")
        else:
            with open(p, encoding="utf-8") as f:
                g = json.load(f)
            with open(p, "w", encoding="utf-8", newline="\n") as f:
                json.dump(geo(g), f, separators=(",", ":"))
                f.write("\n")
            gedaan[n] = _som(p)
            with open(GEDAAN, "w", encoding="utf-8", newline="\n") as f:
                json.dump(gedaan, f, indent=1)
                f.write("\n")
            print(n, "turned")


if __name__ == "__main__":
    main("--controle" in sys.argv)
