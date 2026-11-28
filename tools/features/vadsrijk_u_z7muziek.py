"""Z7-ambacht: the music + ambience of zone 7, Vadswatt (VASTELAND_REVAMP zone 7 + Ronde 18), like vadsrijk_u_z6muziek.py.
Java: feature/vadsrijk/geluid (GeluidPlan: themes, bosses, stingers, beds, streken, the z7raid id alias; Z7Klank: the town's mood per
player), feature/vadsrijk/stadsmuziek (StadsMuziek: Vadswatt silent / half / lit) and the town life (ritme + stadsleven Steden).

Writes into sounds.json (add-only):
  vr.geluid.gebied.<thema>          5 area themes (streamed)                    muziek/gebied/<thema>.ogg
  vr.geluid.baas.<baas>[_fase]      9 boss themes + their last-phase loops      muziek/baas/<baas>[_fase].ogg
  vr.geluid.fanfare.<baas>          9 victory fanfares                          muziek/fanfare/<baas>.ogg
  vr.geluid.stinger.<soort>         wijk_licht, centrale                        muziek/stinger/<soort>.ogg
  vr.geluid.bed.<bed> / sfeer.<bed> stoomstil, stoomstad, kopermijn, proefveld  sfeer/bed_<bed>.ogg + one-shots
  vr.stad.muziek.vadswatt[_half|_luid]_<n>, vr.stad.sfeer.vadswatt[_half|_luid], vr.stad.bed.stoomstil|stoomstad
  vr.z7raid.muziek.mo / .wachtzaal  the raid's two non-boss ids (Mo's song = the lit town's Raderlied polka; the silent drone)
plus the Dutch texts of Vadswatt's town life (newspaper, gossip, town name). Ronde 18: en_us = the Dutch text.
The OGGs are committed; make them with (SoundFont: GUHS_SF2, see maak_muziek.py)
  python tools/vadsrijk/geluid/maak_muziek.py vadswatt stoomwals vonkenkoningin ketelsmoor opperdemper grote_demper boorkop posterwand omroep wijsneus wijk_licht centrale
  python tools/vadsrijk/geluid/vadswatt_sfeer.py
Run standalone from the project root:  PYTHONPATH="tools;tools/features" python tools/features/vadsrijk_u_z7muziek.py
"""
import json
import os

A = os.path.join("src", "main", "resources")
SND = os.path.join(A, "assets", "guhs", "sounds", "vadsrijk")

GEBIED = ["vadswatt_oever", "vadswatt_hoeves", "vadswatt_kopermijn", "vadswatt_proefveld", "vadswatt_proefveld_nacht"]
BAZEN = ["stoomwals", "vonkenkoningin", "ketelsmoor", "opperdemper", "grote_demper", "boorkop", "posterwand", "omroep", "wijsneus"]
STINGERS = ["wijk_licht", "centrale"]
STADMUZIEK = ["vadswatt_1", "vadswatt_2", "vadswatt_half_1", "vadswatt_half_2", "vadswatt_luid_1", "vadswatt_luid_2"]
BEDDEN = ["stoomstil", "stoomstad", "kopermijn", "proefveld"]
LOS = {"tik": 2, "sis": 3, "puf": 3, "fluitje": 3, "klonk": 3, "tandwiel": 3, "fluister": 4, "vonk": 3, "druppel": 4, "krekel": 2}


def f(soort, w=1, vol=1.0, pitch=1.0):
    return [{"name": f"guhs:vadsrijk/sfeer/{soort}_{i}", "weight": w, "volume": vol, "pitch": pitch} for i in range(1, LOS[soort] + 1)]


def guh(nrs, w=1, vol=0.5, pitch=1.1):
    return [{"name": f"guhs:guh_ambient{n}", "weight": w, "volume": vol, "pitch": pitch} for n in nrs]


def ev(naam, w=1, vol=1.0, pitch=1.0):
    return {"name": naam, "type": "event", "weight": w, "volume": vol, "pitch": pitch}


# the now-and-then sounds per bed (soft)
SFEER = {
    "stoomstil": f("tik", 2, 0.35) + f("fluister", 3, 0.3) + f("sis", 1, 0.25),
    "stoomstad": f("puf", 3, 0.45) + f("tandwiel", 2, 0.4) + f("fluitje", 2, 0.35) + f("klonk", 1, 0.3) + f("sis", 1, 0.3),
    "kopermijn": f("druppel", 3, 0.45) + f("klonk", 1, 0.25) + f("tandwiel", 1, 0.25),
    "proefveld": f("vonk", 3, 0.4) + f("puf", 1, 0.35) + f("krekel", 1, 0.3),
}
STAD_SFEER = {
    # silent: a clock somewhere, whispers behind the shutters, a valve that sighs; one muffled guh now and then
    "vadswatt": f("tik", 3, 0.4) + f("fluister", 4, 0.35) + f("sis", 1, 0.25) + guh([3, 7], 1, 0.25, 0.9),
    # half lit: the first puffs and gears, the guhs dare to talk again
    "vadswatt_half": f("puf", 2, 0.4) + f("tandwiel", 2, 0.4) + f("tik", 1, 0.3) + f("fluister", 1, 0.25) + guh([2, 5, 9], 2, 0.45, 1.1),
    # lit: whistles, hammers, gears, laughing guhs, the clock bell
    "vadswatt_luid": f("fluitje", 3, 0.45) + f("puf", 2, 0.45) + f("tandwiel", 2, 0.45) + f("klonk", 1, 0.35)
                     + guh([2, 5, 9, 12], 3, 0.5, 1.15) + [ev("minecraft:block.bell.use", 1, 0.15, 1.2)],
}


def sounds(d):
    for t in GEBIED:
        d[f"vr.geluid.gebied.{t}"] = {"sounds": [{"name": f"guhs:vadsrijk/muziek/gebied/{t}", "stream": True}]}
    for b in BAZEN:
        d[f"vr.geluid.baas.{b}"] = {"sounds": [{"name": f"guhs:vadsrijk/muziek/baas/{b}", "stream": True}]}
        d[f"vr.geluid.baas.{b}_fase"] = {"sounds": [{"name": f"guhs:vadsrijk/muziek/baas/{b}_fase", "stream": True}]}
        d[f"vr.geluid.fanfare.{b}"] = {"sounds": [{"name": f"guhs:vadsrijk/muziek/fanfare/{b}"}]}
    for s in STINGERS:
        d[f"vr.geluid.stinger.{s}"] = {"sounds": [{"name": f"guhs:vadsrijk/muziek/stinger/{s}"}]}
    for b in BEDDEN:
        d[f"vr.geluid.bed.{b}"] = {"sounds": [{"name": f"guhs:vadsrijk/sfeer/bed_{b}"}]}
        d[f"vr.geluid.sfeer.{b}"] = {"sounds": SFEER[b]}
    for n in STADMUZIEK:
        d[f"vr.stad.muziek.{n}"] = {"sounds": [{"name": f"guhs:vadsrijk/muziek/stad/{n}", "stream": True}]}
    for stad, l in STAD_SFEER.items():
        d[f"vr.stad.sfeer.{stad}"] = {"sounds": l}
    d["vr.stad.bed.stoomstil"] = {"sounds": [{"name": "guhs:vadsrijk/sfeer/bed_stoomstil"}]}
    d["vr.stad.bed.stoomstad"] = {"sounds": [{"name": "guhs:vadsrijk/sfeer/bed_stoomstad"}]}
    # the raid's non-boss ids (sounds.json only; its boss ids are mapped in GeluidPlan.alias)
    d["vr.z7raid.muziek.mo"] = {"sounds": [{"name": "guhs:vadsrijk/muziek/stad/vadswatt_luid_1", "stream": True}]}
    d["vr.z7raid.muziek.wachtzaal"] = {"sounds": [{"name": "guhs:vadsrijk/sfeer/bed_stoomstil"}]}


# ---- Vadswatt's town life (ritme: name, newspaper; stadsleven: name, gossip pool z7). Dutch; en_us the same. ---------------------
TEKSTEN = {
    "vadsrijk.uritme.stad.vadswatt": "Vadswatt",
    "vadsrijk.uritme.krant.titel.vadswatt": "Het Vadswattse Pluizenblaadje",
    "vadsrijk.uritme.krant.nieuws.vadswatt.1": "Tandwiel van de Klokspits weer gevonden. Het lag de hele tijd onder de kat.",
    "vadsrijk.uritme.krant.nieuws.vadswatt.2": "Uitvinder bouwt een machine die koekjes uitdeelt. Machine eet ze zelf op. Onderzoek loopt, njeg.",
    "vadsrijk.uritme.krant.nieuws.vadswatt.3": "Zweeftram rijdt weer! Passagiers juichen. Eerst zachtjes, toen heel hard.",
    "vadsrijk.uritme.krant.nieuws.vadswatt.4": "Monteur poetst het koper van de Ophaalbrug zo glimmend dat de meeuwen zichzelf zien. Vahoeg.",
    "vadsrijk.uritme.krant.nieuws.vadswatt.5": "Stoomcarrousel draait drie rondjes extra. Niemand weet waarom, iedereen vindt het vads.",
    "vadsrijk.uritme.krant.nieuws.vadswatt.6": "Burgemeester Hoogehoed verliest zijn hoge hoed in een stoomgeiser. Hoed nu op het dak van het stadhuis.",
    "vadsrijk.stadsleven.stad.vadswatt": "Vadswatt",
    "vadsrijk.stadsleven.roddel.z7.0": "Psst. Ik hoorde dat de Centrale vroeger zó hard zoemde dat de koekjes ervan rezen.",
    "vadsrijk.stadsleven.roddel.z7.1": "Mijn opwindmuisje loopt alleen achteruit. Ik denk dat hij heimwee heeft, njeg.",
    "vadsrijk.stadsleven.roddel.z7.2": "Wie heeft er smeerhars op de deurklink van de Academie gedaan? Professor Piepklep plakt er nog aan.",
    "vadsrijk.stadsleven.roddel.z7.3": "Op het dak van de Bloementoren zoemen de bijen weer. Dakhoning, vahoeg!",
    "vadsrijk.stadsleven.roddel.z7.4": "Ze zeggen dat er diep in De Kopermijn een héél oud Guhrad ligt. Het eerste van allemaal.",
    "vadsrijk.stadsleven.roddel.z7.5": "Die Dempers met hun oorwarmers. Ik zwaai, ze zwaaien niet terug. Te stil om te zwaaien.",
    "vadsrijk.stadsleven.roddel.z7.6": "De koperbaars in de Binnenhaven bijt beter als je hem een liedje fluit. Zachtjes, dan.",
    "vadsrijk.stadsleven.roddel.z7.7": "Mijn hoge hoed is hoger dan die van de buurman. Twee tandwieltjes hoger.",
    "vadsrijk.stadsleven.roddel.z7.8": "Bij de Pluishoeve groeit het zachtste poetskatoen. Mijn ketel glimt ervan als een spiegel.",
    "vadsrijk.stadsleven.roddel.z7.9": "Als de buizen roze gloeien, weet je: daar heeft iemand de stroom teruggebracht. Vads!",
}


def bestanden():
    l = [os.path.join("muziek", "gebied", t) for t in GEBIED]
    l += [os.path.join("muziek", "baas", b + x) for b in BAZEN for x in ("", "_fase")]
    l += [os.path.join("muziek", "fanfare", b) for b in BAZEN] + [os.path.join("muziek", "stinger", s) for s in STINGERS]
    l += [os.path.join("muziek", "stad", n) for n in STADMUZIEK] + [os.path.join("sfeer", "bed_" + b) for b in BEDDEN]
    l += [os.path.join("sfeer", f"{s}_{i}") for s, n in LOS.items() for i in range(1, n + 1)]
    return l


def controleer():
    mis = [p for p in bestanden() if not os.path.exists(os.path.join(SND, p + ".ogg"))]
    if mis:
        raise SystemExit(f"vadsrijk_u_z7muziek: sounds missing: {mis} (run tools/vadsrijk/geluid/maak_muziek.py + vadswatt_sfeer.py)")


def build(h):
    controleer()
    h.patch_json(os.path.join(A, "assets", "guhs", "sounds.json"), sounds)
    for k, nl in TEKSTEN.items():
        h.lang(k, nl, nl)


def _schrijf(p, d):
    with open(p, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(d, fh, indent=2, ensure_ascii=False)
        fh.write("\n")


def _direct():
    controleer()
    p = os.path.join(A, "assets", "guhs", "sounds.json")
    with open(p, encoding="utf-8") as fh:
        d = json.load(fh)
    sounds(d)
    _schrijf(p, d)
    for taal in ("nl_nl", "en_us"):
        p = os.path.join(A, "assets", "guhs", "lang", f"{taal}.json")
        with open(p, encoding="utf-8") as fh:
            d = json.load(fh)
        d.update(TEKSTEN)
        _schrijf(p, d)
    print(f"vadsrijk_u_z7muziek: {len(bestanden())} files checked, sounds.json patched, {len(TEKSTEN)} texts")


if __name__ == "__main__":
    _direct()
