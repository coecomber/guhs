package nl.juiced.guhs.feature.guhscape.gevecht;

import java.util.List;

/**
 * Guhscape combat: the kinds of weapon (MECHANIEK 5.5), each with its own speed in game ticks, its reach and its own list of fighting
 * styles (MECHANIEK 5.2; the four melee kinds Precies / Agressief / Verdedigend / Gecontroleerd, per style its own attack kind).
 */
public enum GsWapenSoort {
    ONBEWAPEND("onbewapend", 4, 1, Klasse.MELEE, List.of(
            new Stijl("pootje", GsAanvalType.PLET, StijlSoort.PRECIES),
            new Stijl("trap", GsAanvalType.PLET, StijlSoort.AGRESSIEF),
            new Stijl("afweren", GsAanvalType.PLET, StijlSoort.VERDEDIGEND))),
    DOLK("dolk", 4, 1, Klasse.MELEE, List.of(
            new Stijl("prikken", GsAanvalType.STEEK, StijlSoort.PRECIES),
            new Stijl("uitval", GsAanvalType.STEEK, StijlSoort.AGRESSIEF),
            new Stijl("hakken", GsAanvalType.HAK, StijlSoort.AGRESSIEF),
            new Stijl("afweren", GsAanvalType.STEEK, StijlSoort.VERDEDIGEND))),
    ZWAARD("zwaard", 4, 1, Klasse.MELEE, List.of(
            new Stijl("prikken", GsAanvalType.STEEK, StijlSoort.PRECIES),
            new Stijl("uitval", GsAanvalType.STEEK, StijlSoort.AGRESSIEF),
            new Stijl("hakken", GsAanvalType.HAK, StijlSoort.GECONTROLEERD),
            new Stijl("afweren", GsAanvalType.STEEK, StijlSoort.VERDEDIGEND))),
    LANGZWAARD("langzwaard", 5, 1, Klasse.MELEE, List.of(
            new Stijl("kappen", GsAanvalType.HAK, StijlSoort.PRECIES),
            new Stijl("hakken", GsAanvalType.HAK, StijlSoort.AGRESSIEF),
            new Stijl("uitval", GsAanvalType.STEEK, StijlSoort.GECONTROLEERD),
            new Stijl("afweren", GsAanvalType.HAK, StijlSoort.VERDEDIGEND))),
    STRIJDBIJL("strijdbijl", 6, 1, Klasse.MELEE, List.of(
            new Stijl("kappen", GsAanvalType.HAK, StijlSoort.PRECIES),
            new Stijl("hakken", GsAanvalType.HAK, StijlSoort.AGRESSIEF),
            new Stijl("beuken", GsAanvalType.PLET, StijlSoort.AGRESSIEF),
            new Stijl("afweren", GsAanvalType.HAK, StijlSoort.VERDEDIGEND))),
    KNOTS("knots", 5, 1, Klasse.MELEE, List.of(
            new Stijl("beuken", GsAanvalType.PLET, StijlSoort.PRECIES),
            new Stijl("rammen", GsAanvalType.PLET, StijlSoort.AGRESSIEF),
            new Stijl("prikken", GsAanvalType.STEEK, StijlSoort.GECONTROLEERD),
            new Stijl("afweren", GsAanvalType.PLET, StijlSoort.VERDEDIGEND))),
    SPEER("speer", 5, 1, Klasse.MELEE, List.of(
            new Stijl("uitval", GsAanvalType.STEEK, StijlSoort.GECONTROLEERD),
            new Stijl("zwiepen", GsAanvalType.HAK, StijlSoort.GECONTROLEERD),
            new Stijl("beuken", GsAanvalType.PLET, StijlSoort.GECONTROLEERD),
            new Stijl("afweren", GsAanvalType.STEEK, StijlSoort.VERDEDIGEND))),
    KORTBOOG("kortboog", 4, 7, Klasse.BOOG, List.of(
            new Stijl("precies", GsAanvalType.BOOG, StijlSoort.PRECIES),
            new Stijl("snel", GsAanvalType.BOOG, StijlSoort.SNEL),
            new Stijl("langeafstand", GsAanvalType.BOOG, StijlSoort.LANGEAFSTAND))),
    LANGBOOG("langboog", 6, 9, Klasse.BOOG, List.of(
            new Stijl("precies", GsAanvalType.BOOG, StijlSoort.PRECIES),
            new Stijl("snel", GsAanvalType.BOOG, StijlSoort.SNEL),
            new Stijl("langeafstand", GsAanvalType.BOOG, StijlSoort.LANGEAFSTAND))),
    WERPPIJLTJE("werppijltje", 3, 3, Klasse.WERP, List.of(
            new Stijl("precies", GsAanvalType.BOOG, StijlSoort.PRECIES),
            new Stijl("snel", GsAanvalType.BOOG, StijlSoort.SNEL),
            new Stijl("langeafstand", GsAanvalType.BOOG, StijlSoort.LANGEAFSTAND))),
    STAF("staf", 5, 1, Klasse.MELEE, List.of(
            new Stijl("beuken", GsAanvalType.PLET, StijlSoort.PRECIES),
            new Stijl("rammen", GsAanvalType.PLET, StijlSoort.AGRESSIEF),
            new Stijl("afweren", GsAanvalType.PLET, StijlSoort.VERDEDIGEND),
            new Stijl("spreuk", GsAanvalType.MAGIE, StijlSoort.SPREUK),
            new Stijl("spreuk_verdedigend", GsAanvalType.MAGIE, StijlSoort.SPREUK_VERDEDIGEND)));

    /** Melee, bow (needs arrows), thrown (the weapon is the ammunition). */
    public enum Klasse { MELEE, BOOG, WERP }

    /** The kinds of style and what they do (MECHANIEK 5.2). */
    public enum StijlSoort {
        PRECIES("precies"), AGRESSIEF("agressief"), VERDEDIGEND("verdedigend"), GECONTROLEERD("gecontroleerd"),
        SNEL("snel"), LANGEAFSTAND("langeafstand"), SPREUK("spreuk"), SPREUK_VERDEDIGEND("spreuk_verdedigend");

        public final String id;

        StijlSoort(String id) {
            this.id = id;
        }

        /** Hidden bonus levels: attack, strength, defence (melee) / ranged for both (ranged). */
        public int aanvalPlus() {
            return switch (this) {
                case PRECIES -> 3;
                case GECONTROLEERD -> 1;
                default -> 0;
            };
        }

        public int krachtPlus() {
            return switch (this) {
                case AGRESSIEF -> 3;
                case GECONTROLEERD -> 1;
                default -> 0;
            };
        }

        public int verdPlus() {
            return switch (this) {
                case VERDEDIGEND, LANGEAFSTAND, SPREUK_VERDEDIGEND -> 3;
                case GECONTROLEERD -> 1;
                default -> 0;
            };
        }
    }

    /** One style: its name (lang key part), the attack kind, what it trains. */
    public record Stijl(String id, GsAanvalType type, StijlSoort soort) {
    }

    public final String id;
    /** Game ticks between attacks. */
    public final int snelheid;
    /** Reach in tiles (melee 1: straight next to it). */
    public final int bereik;
    public final Klasse klasse;
    public final List<Stijl> stijlen;

    GsWapenSoort(String id, int snelheid, int bereik, Klasse klasse, List<Stijl> stijlen) {
        this.id = id;
        this.snelheid = snelheid;
        this.bereik = bereik;
        this.klasse = klasse;
        this.stijlen = stijlen;
    }

    public Stijl stijl(int i) {
        return stijlen.get(Math.max(0, Math.min(stijlen.size() - 1, i)));
    }

    public boolean afstand() {
        return klasse != Klasse.MELEE;
    }

    public static GsWapenSoort van(String id) {
        for (GsWapenSoort s : values()) {
            if (s.id.equals(id)) {
                return s;
            }
        }
        return ONBEWAPEND;
    }
}
