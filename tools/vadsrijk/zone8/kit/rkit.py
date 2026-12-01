"""rkit (zone 8 kit): so that code copied from renders-ridders/_bron runs unchanged (`import rkit as K`). The real thing: adapter.py."""
from adapter import *  # noqa: F401,F403
from adapter import Venster, Wereld, Mix, Laag, hash3, vnoise, vnoise3, naam, log, glad, bestaat  # noqa: F401


class _V:
    """The render kit's V: only has_block."""

    @staticmethod
    def has_block(n):
        return bestaat(n)


V = _V()
R = E = None


def vlak(rgb, a=1.0):
    return tuple(rgb)


def schuim(*a, **k):
    """(drawn foam: nothing in the game)"""
