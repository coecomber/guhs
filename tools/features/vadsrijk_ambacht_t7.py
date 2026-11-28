"""
Z7-ambacht "T7 in Vadswatt": tier T7 of the Ambachten (zone 7, Vadswatt, the copper/brass/steam town; VASTELAND_REVAMP zone 7 +
Ronde 18). Java: feature/vadsrijk/ambacht/Zone7Haken (the zone-7 gathering groups, the Vadswatt teachers' workshops, the open tier),
Materialen (the T7 materials, the Raderkern), Recepten/Eten/Brouwsels (the T7 jewellery and Koken row), AmbachtXp (T7 from 56, cap 70
while zone 7 is open).

One source for:
  - the icons of the T7 materials, the Raderkern, the T7 dishes/potions and the story item Raderkoppeling (the t-ambacht painters);
  - every new text: the material names + flavour, the zone-7 group names, the T7 recipe names, the made pieces' names
    (vadsrijk.loot.mw_t7_*), the dishes/potions, the "only in Vadswatt" line, the book page title.
    Ronde 18 / BRIEF_Z7: all texts are Dutch and en_us gets the same Dutch text (no English overlay).

Standalone (from the project root): PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_ambacht_t7.py
"""
import json
import os

from vadsrijk_economie import Doek, _licht, drankje
import vadsrijk_t_ambacht as T
import vadsrijk_u_ambacht2 as U

R = os.path.join("src", "main", "resources")
A = os.path.join(R, "assets", "guhs")
S = "vadsrijk.ambacht."

TEKSTEN = {}   # key -> Dutch (en_us gets the same)


def t(k, nl):
    assert k not in TEKSTEN, k
    TEKSTEN[k] = nl


# ---- the T7 materials (same ids as Materialen.java) ----------------------------------------------------------------------------
MATERIALEN = {   # id: (painter, colour, Dutch name, flavour)
    "vadskoper": ("erts", 0xE8885A, "Vadskoper", "Groen uitgeslagen koper uit De Kopermijn. Gloeit een beetje roze als je er lief tegen doet (T7)."),
    "stoomeikhout": ("hout", 0x8A6A4A, "Stoomeikhout", "Hout van de stoomeiken van het platteland. Ruikt naar warme ketel en een beetje naar koekjes (T7)."),
    "smeerhars": ("hars", 0xC8963A, "Smeerhars", "Kleverige hars van de stoomeik. Elk tandwiel van Vadswatt draait erop, njeg (T7)."),
    "dakmunt": ("kruid", 0x6AD8A8, "Dakmunt", "Munt uit de daktuintjes van Vadswatt. Groeit tussen de schoorstenen, waar het lekker warm is (T7)."),
    "poetskatoen": ("vezel", 0xF4ECE0, "Poetskatoen", "Zacht katoen van de Pluishoeve. De monteurs poetsen er hun koper mee tot het vahoeg glimt (T7)."),
    "koperbaars": ("vis", 0xD8844A, "Koperbaars", "Een baars met schubben als oude centen. Zwemt in elk kanaal van Vadswatt (T7)."),
    "gloeipaling": ("vis", 0xFF6FC8, "Gloeipaling", "Een paling die 's nachts roze oplicht, net als de buizen van de stad (T7)."),
    "stoommeerval": ("vis", 0x8A9AA8, "Stoommeerval", "Een snorrige meerval die alleen bijt als het regent. Puft bubbeltjes uit zijn neus (T7)."),
    "dakhoning": ("honing", 0xF0B060, "Dakhoning", "Honing van de bijen op de daktuinen. Smaakt naar munt en een snufje roet (zone 7)."),
    "molenhoning": ("honing", 0xE8C878, "Molenhoning", "Honing van de bijen bij de windmolens van de hoeves. Zoet als een zondagmiddag (zone 7)."),
}
KERN = ("raderkern", 0xE8A050, "Raderkern", "Een bazenkern uit zone 7, met een tandwieltje dat nog zachtjes tikt. Nodig voor Meesterwerk-sieraden (T7).")
ETEN = {   # id: (shape, colour, Dutch)
    "dakmuntsoep": ("kom", 0x6AD8A8, "Dakmuntsoep"),
    "ketelstoofpot": ("bord", 0x8A6A4A, "Ketelstoofpot"),
    "raderfeestmaal": ("feest", 0xE8885A, "Raderfeestmaal"),
}
DRANKEN = {   # id: (colour, Dutch item name, Dutch recipe name)
    "stoom_vadsdrank": (0xFF7AB8, "Gebrouwen Stoom-Vadsdrank", "Stoom-Vadsdrank"),
    "stoom_energiedrank": (0x7AE8D8, "Gebrouwen Stoom-Energiedrank", "Stoom-Energiedrank"),
    "vonkelixer": (0xFF5AA8, "Vonkelixer", "Vonkelixer"),
}
for _id, (_s, _k, _n, _u) in MATERIALEN.items():
    t(f"item.guhs.vr_amb_{_id}", _n)
    t(f"item.guhs.vr_amb_{_id}.uitleg", _u)
t(f"item.guhs.vr_amb_kern_{KERN[0]}", KERN[2])
t(f"item.guhs.vr_amb_kern_{KERN[0]}.uitleg", KERN[3])

# ---- dishes, potions and their recipes --------------------------------------------------------------------------------------------
for _id, (_s, _k, _nl) in ETEN.items():
    t(f"item.guhs.vr_amb_eten_{_id}", _nl)
    t(S + "recept." + _id, _nl)
for _id, (_k, _nl, _rnl) in DRANKEN.items():
    t(f"item.guhs.vr_amb_drank_{_id}", _nl)
    t(S + "recept." + _id, _rnl)

# ---- the T7 jewellery (Maatwerk + Meesterwerk), the made pieces' names, the core from splinters --------------------------------------
TIER7 = ("Vadskoperen", "Poetskatoenen", "Raderkern-")
for _s in T.SIERADEN:
    t(S + f"recept.{_s}_t7", T.MW_TIER[_s].format(*TIER7))
    t(S + f"recept.meester_{_s}_t7", T.MEESTER_NAAM[_s].format(*TIER7).replace("- ", "-"))
for _id in T.MW:
    t(f"vadsrijk.loot.mw_t7_{_id}", T.MW_TIER[_id].format(*TIER7).replace("- ", "-"))
t(S + "recept.kern_rader", "Raderkern (uit splinters)")

# ---- where things are made, the book ---------------------------------------------------------------------------------------------
t(S + "werk.vadswatt", "Alleen in de werkplaatsen van Vadswatt (zone 7). Vraag het een leermeester daar, njeg!")
t(S + "boek.cat.plekken.7", "Plekken zone 7")
t(S + "tier.7", "tier 7")

# ---- the zone-7 gathering groups (Zone7Haken.PLEKKEN + the bee meadows) -------------------------------------------------------------
GROEPEN = {
    "z7_mijn_kopermijn": "de eerste hal van De Kopermijn",
    "z7_mijn_mijnkamer": "de groene kopervenen bij de ingang van De Kopermijn",
    "z7_mijn_weerheuvel": "de rotsen van de Weerheuvel",
    "z7_mijn_proefveld": "de kraters bij het zeppelinwrak op het proefveld",
    "z7_hout_wortelhoeve": "de stoomeiken bij de Wortelhoeve",
    "z7_hout_windpark": "de stoomeiken bij de Knabbelhoeve",
    "z7_hout_noordweg": "de stoomeiken langs de noordweg",
    "z7_pluk_hoogkas": "de Hoogkas van Vadswatt",
    "z7_pluk_bloemenhof": "de daktuintjes rond het Bloemenhof",
    "z7_pluk_pluishoeve": "de katoenvelden van de Pluishoeve",
    "z7_pluk_proeftuin": "de proeftuin van de Uitvindersacademie",
    "z7_vis_binnenhaven": "de Binnenhaven van Vadswatt",
    "z7_vis_sluis": "de grote sluis van de Havenwijk",
    "z7_vis_noordhaven": "de kades van de Noordhaven",
    "z7_vis_gracht": "de westgracht bij het Kadepoortje",
    "z7_vis_reservoir": "het reservoir van de Vadsschroef",
    "z7_korf_daktuinen": "de daktuinen rond de Bloementoren",
    "z7_korf_molens": "de bloemenwei bij de Knabbelhoeve",
}
# Ronde 19: the no-man's-land groups between zones 6 and 7 (NiemandslandHaken; they count for the nearest zone)
GROEPEN.update({
    "nl_vis_vissersplek": "het vissersplekje aan De Vadsstroom",
    "nl_vis_brug": "De Vadsstroom onder de grote brug",
    "nl_vis_rivierbocht": "de brede bocht van De Vadsstroom, west van de brug",
    "nl_vis_kar": "De Vadsstroom bij de omgevallen kar",
    "nl_pluk_bloemenweide": "de bloemenweide in het niemandsland",
    "nl_pluk_uitkijk": "de wei rond de vervallen uitkijktoren",
    "nl_hout_bosrand": "de eerste bomen voor de velden van Vadswatt",
    "nl_mijn_steenheuvel": "de rotsheuvel ten oosten van De Vadsstroom",
    "nl_mijn_zijdeheuvel": "de rotsrand waar de woestijn ophoudt",
    "nl_korf_bloemenweide": "de bijenkorf in de bloemenweide",
    "nl_korf_uitkijk": "de bloemen rond de vervallen uitkijktoren",
})
for _id, _nl in GROEPEN.items():
    t(S + "groep." + _id, _nl)


# ======================================================================================================================
# icons
# ======================================================================================================================
def raderkoppeling():
    """The story item: a brass gear coupling (two meshing gears on an axle, pink glow in the middle)."""
    d = Doek()
    messing, donker, roze = (226, 178, 84), (150, 104, 44), (255, 120, 190)
    for cx, cy, r in ((6, 9, 4.2), (11, 6, 3.2)):
        d.disc(cx, cy, r, donker)
        d.disc(cx, cy, r - 0.9, messing)
        for i in range(8):
            import math
            a = i * math.pi / 4
            d.px(int(round(cx + math.cos(a) * (r + 0.6))), int(round(cy + math.sin(a) * (r + 0.6))), donker)
        d.disc(cx, cy, 1.1, roze)
    d.lijn(2, 14, 14, 2, _licht(messing, 0.8))
    d.schaduw()
    return d.rand()


def _assets():
    for _id, (s, k, _n, _u) in MATERIALEN.items():
        T._item(f"vr_amb_{_id}", U.SCHILDER[s](T._hex(k)))
    T._item(f"vr_amb_kern_{KERN[0]}", T.kern(T._hex(KERN[1])))
    for _id, (s, k, _n) in ETEN.items():
        T._item(f"vr_amb_eten_{_id}", T.eten(s, T._hex(k)))
    for _id, (k, *_r) in DRANKEN.items():
        T._item(f"vr_amb_drank_{_id}", drankje(T._hex(k)))
    # the story item's own icon (vadsrijk_ambacht_verhaal.py writes its model with this texture)
    raderkoppeling().png(os.path.join(A, "textures", "item", T.ITEM_TEX, "vr_amb_verhaal_raderkoppeling.png"))


def build(h):
    _assets()
    for k, nl in TEKSTEN.items():
        h.lang(k, nl, nl)   # (make_v2.lang(key, en, nl): en_us = the Dutch text, Ronde 18)


def _direct():
    _assets()
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as f:
            data = json.load(f)
        data.update(TEKSTEN)
        T._schrijf(p, data)
    print(f"vadsrijk_ambacht_t7: {len(TEKSTEN)} texts (nl_nl + en_us)")


if __name__ == "__main__":
    _direct()
