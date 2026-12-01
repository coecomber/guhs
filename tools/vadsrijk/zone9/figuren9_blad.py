"""Contact sheets of the REAL model files of slice figuren (geo + texture + a moment of the animation), with the concept renderer.
python tools/vadsrijk/zone9/figuren9_blad.py [blad ...] [snel]      -> guhs_vw_tools/z9_figuren_beelden/
"""
import ctypes
import json
import os
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HIER, "..", "..", ".."))
WERK = os.path.abspath(os.path.join(ROOT, ".."))
sys.path.insert(0, os.path.join(WERK, "renders-sprookjes", "_bron", "npc"))
sys.path.insert(0, HIER)
try:
    ctypes.windll.kernel32.SetPriorityClass(ctypes.windll.kernel32.GetCurrentProcess(), 0x40)
except (AttributeError, OSError):
    pass
import figuren9 as F                                          # noqa: E402
import b_npc as B                                             # noqa: E402
import toon as T                                              # noqa: E402
import mountkit as K                                          # noqa: E402

UIT = os.path.join(WERK, "guhs_vw_tools", "z9_figuren_beelden")
T.KLAD = os.path.join(UIT, "klad")
os.makedirs(T.KLAD, exist_ok=True)
E = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
VERBERG = {"pietje": ["hoedje"], "guheizer": ["sok"], "niks": ["brei"], "noppes": ["brei"], "nogmeer": ["boterham"], "lelijk": ["m_*"]}
NA = {"pietje": [], "guheizer": [], "niks": ["hand_l", "hand_r"], "noppes": ["hand_l", "hand_r"], "nogmeer": ["stapel"], "lelijk": ["l_*"], "hein": ["banden"]}


def laad(naam, tex=None, verberg=()):
    m = K.laad(os.path.join(E, "geckolib", "models", "entity", naam + ".geo.json"), os.path.join(E, "textures", "entity", (tex or naam) + ".png"))
    m["g"]["bones"] = [dict(b) for b in m["g"]["bones"]]
    for b in m["g"]["bones"]:
        if any(v == b["name"] or (v.endswith("*") and b["name"].startswith(v[:-1])) for v in verberg):
            b["cubes"] = []
    return m


def figuur(fid, na=False):
    if fid in F.BLUBS:
        hide = [q + n for n in F.BLUBS if n != fid for q in ("v_", "r_")] + ([] if fid == "drup" else ["wolkje"])
        return laad("vr_z9_npc_blub", "vr_z9_npc_" + fid, hide), F.BLUBMAAT[0]
    if fid == "lelijk":
        return laad("vr_z9_npc_lelijk", None, (NA if na else VERBERG)[fid]), F.LELIJK[3]
    return laad("vr_z9_npc_" + fid, None, (NA if na else VERBERG).get(fid, [])), F.FIGUREN[fid][1]


def pose(fid, anim, t):
    n = "blub" if fid in F.BLUBS else fid
    a = json.load(open(os.path.join(E, "geckolib", "animations", "entity", f"vr_z9_npc_{n}.animation.json"), encoding="utf-8"))["animations"][anim]
    uit = {}
    for b, kan in a["bones"].items():
        d = {}
        for naam, key in (("rotation", "rot"), ("position", "pos")):
            if naam in kan:
                ks = sorted((float(k), v) for k, v in kan[naam].items())
                v = ks[0][1]
                for (t0, v0), (t1, v1) in zip(ks, ks[1:]):
                    if t0 <= t <= t1:
                        v = [v0[i] + (v1[i] - v0[i]) * (t - t0) / (t1 - t0) for i in range(3)]
                d[key] = v
        uit[b] = d
    return uit


def blad(naam, titel, ids, kol=6, kw=300, kh=330, grond="pad", na=False, anim="idle", t=0.0):
    from PIL import Image, ImageDraw
    rij = []
    for fid in ids:
        m, s = figuur(fid, na)
        h = T.hoogte(m) * s
        # every picture at its own scale so a figure fills its card; the height is in the caption
        im = B.kaart("f_" + fid + naam, [(m, 0, 0, 180, s, pose(fid, anim, t))], (max(2, int(s * 2) + (3 if fid in ("doornguhsje", "wolfbed", "kleinejan", "wolf", "kikkerblub") else 0)),) * 2, grond, sc=110, yaw=18)
        rij.append((fid, h, im))
    r = (len(rij) + kol - 1) // kol
    W, H = kol * kw + 20, r * kh + 70
    b = Image.new("RGB", (W, H), (252, 247, 240))
    d = ImageDraw.Draw(b)
    d.text((16, 12), titel, font=T.font(34), fill=(96, 52, 70))
    for i, (fid, h, im) in enumerate(rij):
        x, y = 10 + i % kol * kw, 64 + i // kol * kh
        s = min((kw - 24) / im.width, (kh - 44) / im.height)
        im = im.resize((max(1, int(im.width * s)), max(1, int(im.height * s))), Image.LANCZOS)
        d.rounded_rectangle((x + 4, y + 2, x + kw - 4, y + kh - 6), 14, fill=(255, 255, 255), outline=(228, 196, 150), width=2)
        b.paste(im, (int(x + kw / 2 - im.width / 2), y + kh - 12 - im.height), im)
        d.text((x + kw / 2, y + 16), f"{fid}  {h:.1f}".replace(".", ","), font=T.font(17), fill=(140, 56, 78), anchor="mm")
    p = os.path.join(UIT, naam + ".png")
    b.save(p)
    print(p, b.size, flush=True)


G1 = ["kantlijn", "voetnoot", "zetfout", "garen", "leeslamp", "kolom", "hoofdletter", "vlechtje", "optijd", "huurder", "geeuw", "wekker"]
G2 = ["doornguhsje", "wafel", "peperkoek", "kaas", "wolf", "guhbin", "kleinejan", "tukje", "guhcinderella", "schoenlepel", "poef", "truffel"]
G3 = ["roodguhpje", "wolfbed", "stamppot", "kiek", "sneeuwguhtje", "spiegel", "kijkmij", "kikkerblub", "stuiter", "hein", "lelijk", "kwaak"]
G4 = list(F.BLUBS) + ["koor", "reiger", "guheizer", "sleep", "niks", "noppes", "zegthet", "alice", "haas", "hoedenguh", "grijnsguh"]
G5 = ["hartenguhgin", "remise", "pietje", "gelaarsd", "markies", "grootspraak", "links", "repelguhtje", "vlasje", "nogmeer"]
BLADEN = {
    "figuren_1": ("Zone 9, echte modelbestanden (1): De Boekenlegger, 01, 02", G1, {}), "figuren_2": ("(2): 02, 03, 04, 05", G2, {}),
    "figuren_3": ("(3): 06, 07, 08, 09", G3, {}), "figuren_4": ("(4): de zeven Blubs (een model), 09, 10, 11", G4, {}), "figuren_5": ("(5): 11, 12, 13", G5, {}),
    "figuren_na": ("Na de slotregel (per kijker)", list(NA), dict(na=True)),
    "beweging_1": ("idle op 2,8 s (1)", G1 + G2, dict(t=2.8)), "beweging_2": ("idle op 2,8 s (2)", G3 + G4, dict(t=2.8)), "beweging_3": ("idle op 2,0 s (3)", G5, dict(t=2.0)),
    "blij": ("blij op 0,3 s", G1 + G3, dict(anim="blij", t=.3)), "praat": ("praat op 0,9 s", G2 + G5, dict(anim="praat", t=.9)),
}
if __name__ == "__main__":
    kies = [a for a in sys.argv[1:] if a != "snel"]
    for n, (ti, ids, kw) in BLADEN.items():
        if not kies or n in kies:
            blad(n, ti, ids, **kw)
