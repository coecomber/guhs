"""
Zone 10 De Holle Berg, slice hallen (Java: feature/vadsrijk/zone10/hallen: the zone-10 blocks and per-player hall decor of the hall slices hal1..hal7 (each its own section)). Empty (z10-contract): the slice fills this module.
Texts: Dutch, en_us the same Dutch (h.lang(key, v, v)); own lang prefix (guhs_vw_tools/Z10_CONTRACT.md), never a long dash.
"""


def build(h):
    _hal3(h)
    _hal67(h)


# ---------------------------------------------------------------------------------------------------- hal 3 Dieptal (slice hal3)
def _hal3(h):
    """the liftkooi of De Lichtschacht (zone10/hallen/Z10Hal3): the ride's title."""
    for k, v in (("vadsrijk.zone10hallen.hal3.lift.titel", "De Liftkooi"),
                 ("vadsrijk.zone10hallen.hal3.lift.omhoog", "Omhoog door De Lichtschacht, naar De Platte Top"),
                 ("vadsrijk.zone10hallen.hal3.lift.omlaag", "Omlaag door De Lichtschacht, naar Dieptal")):
        h.lang(k, v, v)


# ---- hal67 (slice hal67: halls 6 + 7): the lava flower of Het Duimtuintje (assets + texts in tools/vadsrijk/zone10/hal_6_bloem.py)
def _hal67(h):
    import os
    import sys
    sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "vadsrijk", "zone10"))
    import hal_6_bloem
    hal_6_bloem.build(h)
