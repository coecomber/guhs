"""
The pictures of Het Piep Paradijs for guhs.nl/vadsrijk (committed in docs/wiki/vadsrijk_paradijs, like docs/wiki/vadsrijk_renders;
the site build only copies them, see paradijs.beelden):
  vriend_<id>.webp   every creature of the knuffelalbum, rendered from the real model (the mod's own tools/features/pp_plaatje.py with
                     the album's own model + texture table, only bigger than the 48 px album picture)
  pet_<id>.webp, rijdier_<coat>.webp   the four pets and the mount in its four coats
  foto_<place>.webp, kop.webp          the checked renders of the built world (renders-paradijs/gebouwd, outside the repo) + the header band

    python tools/wiki_site/vadsrijk/paradijsbeelden.py          (everything; a missing renders-paradijs only skips the photos)
The map layer of the basin is kaart.py --paradijs.
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", "..", ".."))
UIT = os.path.join(ROOT, "docs", "wiki", "vadsrijk_paradijs")
FOTOS = os.path.join(os.path.dirname(ROOT), "renders-paradijs", "gebouwd")
MAAT = 320
# site name -> render of the built world ("foto" id of a place = its pp_* id without the prefix where there is one)
FOTO = {"overzicht": "overzicht", "muisjesplein": "muisjesplein", "raadhuisje": "raadhuisje", "theewijkje": "theewijkje", "kraamkamer": "kraamkamer",
        "wensboom": "wensboom_eiland", "blub_oever": "blub_oever", "zangkom": "zangkom", "badhuis": "badhuis_strand", "vakantiehoekje": "vakantiehoekje",
        "boomgaard": "boomgaard", "paddenstoelen": "paddenstoelen", "bloemenvelden": "bloemenvelden", "wolkenweide": "wolkenweide",
        "bubbelkoepels": "bubbelkoepels", "sluierval": "sluierval", "ingang_west": "ingang_west", "nacht_wensboom": "nacht_rondje_meertje",
        "sluierval_grotje": "sluierval_grotje", "bellendraaknest": "bellendraaknest"}

UITSNEDE = {"molen": ("muisjesplein", (1000, 150, 1800, 600)), "kaasmarkt": ("muisjesplein", (280, 500, 1080, 950))}   # cut out of a photo
VANBOVEN = ("wortelholletjes", "plonsjesrots")   # no photo: a piece of the map (kaart.py --paradijs first)


def vanboven(root, pos, br=128, ho=72, px=6):
    """A pixelated piece of the map's zoom-0 tiles round a spot."""
    x0, z0 = pos[0] - br // 2, pos[2] - ho // 2
    im = Image.new("RGB", (br, ho))
    for tx in range(x0 // 256, (x0 + br) // 256 + 1):
        for tz in range(z0 // 256, (z0 + ho) // 256 + 1):
            f = os.path.join(root, "docs", "wiki", "vadsrijk_paradijs", "kaart", "tegels", "0", str(tx), f"{tz}.webp")
            if os.path.exists(f):
                im.paste(Image.open(f).convert("RGB"), (tx * 256 - x0, tz * 256 - z0))
    return im.resize((br * px, ho * px), Image.NEAREST)


def main():
    sys.path[:0] = [os.path.join(ROOT, "tools"), os.path.join(ROOT, "tools", "features")]
    from features import pp_plaatje as PP
    from features import vadsrijk_pp_wezens as W
    a = os.path.join(ROOT, "src", "main", "resources", "assets", "guhs")
    os.makedirs(UIT, exist_ok=True)

    def maak(naam, geo, tex, anim=None, t=0.0, alleen=None, weg=(), yaw=35):
        im = PP.plaatje(a, geo, tex, MAAT, anim, t, alleen=alleen, verborgen=weg, yaw=yaw, groot=3)
        im.save(os.path.join(UIT, naam + ".webp"), "WEBP", quality=90)
    for i, (g, tx, alleen, weg, an) in W.PLAATJES.items():
        maak("vriend_" + i, g, tx, (an[0], an[1]) if an else None, an[2] if an else 0.0, alleen, weg)
    sub, tex = W.SUB, "textures/" + W.SUB + "/"
    for pid, geo, tx, an in (("pp_eenhoorntje", "pluiseenhoorntje", "baby_eenhoorntje", "huisdier_eenhoorntje"), ("pp_draakje", "bellendraakje", "bellendraakje", "huisdier_draakje"),
                             ("pp_glimfeetje", "glimfeetje", "glimfeetje", "huisdier_glimfeetje"), ("pp_plonsje", "plonsje_kopje", "plonsje_kopje", "plonsje_kopje")):
        maak("pet_" + pid, f"{sub}/{geo}", tex + tx + ".png", (f"{sub}/{an}", "idle"))
    m = "vr_eco_" + W.MOUNT
    for coat in ("naturel", *W.VACHTEN):
        maak("rijdier_" + coat, m, "textures/entity/" + m + ("" if coat == "naturel" else "_" + coat) + ".png", (m, "idle"))
    n = 0
    for naam, bron in FOTO.items():
        f = os.path.join(FOTOS, bron + ".png")
        if not os.path.exists(f):
            print("  no photo:", f)
            continue
        im = Image.open(f).convert("RGB")
        if naam == "overzicht":   # the header band of the zone page (like the 1024x160 bands of the other zones)
            w = 1024
            k = im.resize((w, round(im.height * w / im.width)), Image.LANCZOS)
            top = round(k.height * 0.46)
            k.crop((0, top, w, top + 160)).save(os.path.join(UIT, "kop.webp"), "WEBP", quality=85)
        im.thumbnail((1000, 1000), Image.LANCZOS)
        im.save(os.path.join(UIT, f"foto_{naam}.webp"), "WEBP", quality=80)
        n += 1
    for naam, (bron, vak) in UITSNEDE.items():
        f = os.path.join(FOTOS, bron + ".png")
        if os.path.exists(f):
            Image.open(f).convert("RGB").crop(vak).save(os.path.join(UIT, f"foto_{naam}.webp"), "WEBP", quality=80)
    from wiki_site.vadsrijk.bron import Bron
    from wiki_site.vadsrijk.paradijs import Paradijs
    P = Paradijs(Bron(ROOT))
    for naam in VANBOVEN:
        vanboven(ROOT, P.poi["pp_" + naam]).save(os.path.join(UIT, f"foto_{naam}.webp"), "WEBP", quality=85)
    print(f"paradise pictures -> {UIT}: {len(W.PLAATJES)} friends, 4 pets, {1 + len(W.VACHTEN)} coats, {n} photos")


if __name__ == "__main__":
    main()
