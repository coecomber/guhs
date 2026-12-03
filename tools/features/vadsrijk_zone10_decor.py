"""
Zone 10 De Holle Berg, slice decor (Java: feature/vadsrijk/zone10/decor + decor/client): the per-player looks the hall slices left open, all drawn
by the client from Z10Stand (hall 5 grey until zone10_hart, the grauw fog of halls 5-7, the Smokkelgeul grate, the cat flap and the great doors of
De Grenspoort, the watch-lamp beams of De Buitenwerken, the cold campfire of hall 7, the Gelukssteentjes in De Gelukswand, the mine bell after di2,
the boorkop kettle after di5). See NOTITIES_Z10_DECOR.md.

No assets and no player-facing texts: it only draws vanilla block models and beams; the dev command /guhs vadsrijk zone10decor answers in plain
Dutch literals (like the other zone-10 dev commands). Kept as the slice's module so later texts (lang prefix vadsrijk.zone10decor.*) have a home.
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)), never a long dash.
"""


def build(h):
    pass
