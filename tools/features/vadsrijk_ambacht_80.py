"""
1.11 "Ambachten tot 80": per-spot levels on the continent, the top materials of the hardest spots (level 70+), something new every 2-3
levels up to 80, the Meesterproeven. Java: feature/vadsrijk/ambacht (AmbachtXp, Zone6Haken/Zone7Haken/NiemandslandHaken, Materialen.top,
Recepten, Eten, Brouwsels, Meesterproeven, Ontgrendel).

One source for:
  - the icons of the four top materials and of the new dishes and drinks (the t-ambacht painters);
  - every new text (Dutch; en_us gets the same Dutch: BRIEF_RONDE4).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_ambacht_80.py
"""
import json
import os

from vadsrijk_economie import drankje
import vadsrijk_t_ambacht as T
import vadsrijk_u_ambacht2 as U

A = os.path.join("src", "main", "resources", "assets", "guhs")
S = "vadsrijk.ambacht."

TEKSTEN = {}   # key -> Dutch (en_us gets the same)


def t(k, nl):
    assert k not in TEKSTEN, k
    TEKSTEN[k] = nl


# ---- the top materials (same ids and colours as Materialen.java) ------------------------------------------------------------------
TOP = {   # id: (painter, colour, Dutch name, flavour)
    "gloeibrons": ("erts", 0xFF8AB8, "Gloeibrons", "Brons uit de diepste aders van De Kopermijn. Gloeit roze, ook als je het licht uitdoet, njeg."),
    "ketelhout": ("hout", 0x6A3A2A, "Ketelhout", "Hout dat jaren naast een stoomketel groeide. Keihard, en het ruikt naar warme koekjes."),
    "vonkenbloem": ("kruid", 0xFFB84A, "Vonkenbloem", "Een bloem die kleine vonkjes niest. Pluk hem voorzichtig, anders nies jij ook. Vahoeg!"),
    "tandwielkarper": ("vis", 0xE8B850, "Tandwielkarper", "Een karper met een rugvin als een tandwiel. De zeldzaamste vis van het hele continent."),
}
for _id, (_s, _k, _n, _u) in TOP.items():
    t(f"item.guhs.vr_amb_{_id}", _n)
    t(f"item.guhs.vr_amb_{_id}.uitleg", _u)
t(S + "vis.top", "Alleen op de moeilijkste plekken van het continent (niveau 70 en hoger).")
t(S + "boek.hint.vis.top", "Alleen op de moeilijkste visplekken van het continent, vanaf niveau 70 (%s).")
t(S + "oogst.top", "Topvondst! Je vond: %s")

# ---- the spot shows its level ---------------------------------------------------------------------------------------------------
t(S + "hud.plek_lv", "%s · niveau %s (rechtsklik)")
t(S + "hud.te_laag_lv", "%s · niveau %s nodig")

# ---- level-ups --------------------------------------------------------------------------------------------------------------------
t(S + "level_nieuw", "Nieuw op niveau %s: %s")
t(S + "level_nieuw.meer", " en nog %s")

# ---- the new dishes and drinks (level 58-80) -----------------------------------------------------------------------------------------
ETEN = {   # id: (shape, colour, Dutch)
    "koperbaarssoep": ("kom", 0xD8844A, "Koperbaarssoep"),
    "gloeipalingspies": ("broodje", 0xFF6FC8, "Gloeipalingspies"),
    "machinistenhapje": ("bord", 0x6AD8A8, "Machinistenhapje"),
    "vonkbloemsalade": ("bord", 0xFFB84A, "Vonkbloemsalade"),
    "ketelkarper": ("bord", 0xE8B850, "Ketelkarper"),
    "vonkenfeestmaal": ("feest", 0xFFB84A, "Vonkenfeestmaal"),
}
DRANKEN = {   # id: (colour, Dutch item name, Dutch recipe name)
    "muntsiroop": (0x6AE8B0, "Gebrouwen Muntsiroop", "Muntsiroop"),
    "vonkenthee": (0xFFA05A, "Gebrouwen Vonkenthee", "Vonkenthee"),
    "koperlimonade": (0xE8885A, "Gebrouwen Koperlimonade", "Koperlimonade"),
    "topelixer": (0xFFD060, "Topelixer", "Topelixer"),
}
for _id, (_s, _k, _nl) in ETEN.items():
    t(f"item.guhs.vr_amb_eten_{_id}", _nl)
    t(S + "recept." + _id, _nl)
for _id, (_k, _nl, _rnl) in DRANKEN.items():
    t(f"item.guhs.vr_amb_drank_{_id}", _nl)
    t(S + "recept." + _id, _rnl)

# ---- the post items (level 61-80, decoration for home) -------------------------------------------------------------------------------
POST = {
    "sierlantaarn": "Vadswatt-sierlantaarn", "windwijzer": "Guh-windwijzer", "mijnoverall": "Mijnoverall", "propellerbloem": "Propellerbloem",
    "gereedschapsriem": "Gereedschapsriem", "teslabol": "Teslabol", "automaatvogeltje": "Automaatvogeltje", "vadsklok": "Vadsklok",
    "knabbelautomaat": "Knabbelautomaat", "guhbeeld": "Guh-beeld",
}
for _id, _nl in POST.items():
    t(S + "recept.post_" + _id, _nl + " (naar huis)")

# ---- the Meesterproeven -------------------------------------------------------------------------------------------------------------
t(S + "proef.kop", "Meesterproeven")
t(S + "proef.regel", "%s (%s/%s)")
t(S + "proef.kort", "Proeven %s/%s")
t(S + "proef.ster", "★")
t(S + "proef.gehaald", "Meesterproef gehaald: %s")
t(S + "proef.alles", "Alle Meesterproeven van %s gehaald! Er staat nu een sterretje achter, VAHOEG!")
PROEVEN = {
    "verzamelen.glinster": "Oogst een glinsterende plek van niveau 74 of hoger (%sx)",
    "verzamelen.perfect": "Oogst perfect op plekken van niveau 64 of hoger (%sx)",
    "verzamelen.top": "Vind topmaterialen op de moeilijkste plekken (%sx)",
    "verzamelen.korf": "Leeg een volle bijenkorf op het continent, niveau 48+ (%sx)",
    "vissen.topvis": "Vang de Tandwielkarper (%sx)",
    "vissen.soorten": "Vang de gewone vis, de nachtvis en de regenvis van Vadswatt (%s soorten)",
    "vissen.perfect": "Vang perfect op plekken van niveau 64 of hoger (%sx)",
    "smeden.perfect": "Smeed een tier 7-Meesterwerk met 100% Vadsigheid (%sx)",
    "smeden.sieraden": "Smeed een ring, ketting, oorbel en armband van tier 7 (%s soorten)",
    "smeden.top": "Maak iets van Gloeibrons (%sx)",
    "koken.feest": "Kook een tier 7-feestmaal met 100% Vadsigheid (%sx)",
    "koken.menu": "Kook verschillende gerechten en drankjes van tier 7 (%s soorten)",
    "koken.perfect": "Kook perfect op tier 7 (%sx)",
}
for _id, _nl in PROEVEN.items():
    t(S + "proef." + _id, _nl)
for _a, _wie, _wat in (("verzamelen", "Sterverzamelaar", "verzamelen"), ("vissen", "Stervisser", "vissen"), ("smeden", "Stersmid", "smeden"),
                       ("koken", "Sterrenkok", "koken")):
    t(f"gui.guhs.titels.naam.vr_amb_{_a}_proef", _wie)
    t(f"gui.guhs.titels.hint.vr_amb_{_a}_proef", f"Haal alle Meesterproeven van {_wat} (niveau 80).")


def _assets():
    for _id, (s, k, _n, _u) in TOP.items():
        T._item(f"vr_amb_{_id}", U.SCHILDER[s](T._hex(k)))
    for _id, (s, k, _n) in ETEN.items():
        T._item(f"vr_amb_eten_{_id}", T.eten(s, T._hex(k)))
    for _id, (k, *_r) in DRANKEN.items():
        T._item(f"vr_amb_drank_{_id}", drankje(T._hex(k)))


def build(h):
    _assets()
    for k, nl in TEKSTEN.items():
        h.lang(k, nl, nl)   # (make_v2.lang(key, en, nl): en_us = the Dutch text)


def _direct():
    _assets()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        T._schrijf(p, data)
    print(f"vadsrijk_ambacht_80: {len(TEKSTEN)} texts (nl_nl + en_us)")


if __name__ == "__main__":
    _direct()
