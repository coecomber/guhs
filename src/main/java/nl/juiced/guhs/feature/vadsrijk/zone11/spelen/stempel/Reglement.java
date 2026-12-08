package nl.juiced.guhs.feature.vadsrijk.zone11.spelen.stempel;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The rules of Het Stempelspel without a world (SPELEN11 8.3). A form has three boxes: a colour, a shape and a word. Four stamps hang on the
 * rack. Three base rules say which stamp goes on which box; every new form adds one rule from {@link Regel#EXTRA} (in a seeded order), and a
 * later rule wins over an earlier one; "never two the same side by side" always goes last. {@link #juist} is the one truth the game, the
 * HUD and the tests use.
 */
public final class Reglement {
    public enum Kleur {
        ROOD, GEEL, BLAUW, GROEN
    }

    public enum Vorm {
        RONDJE, VIERKANT, DRIEHOEK, STER
    }

    /** The stamps: GOEDGEKEURD (green), AFGEWEZEN (red), IN BEHANDELING (yellow), NIET RELEVANT (blue). */
    public enum Stempel {
        GOEDGEKEURD, AFGEWEZEN, IN_BEHANDELING, NIET_RELEVANT;

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** The words on the forms (Dutch on screen as they are here). */
    public static final List<String> WOORDEN = List.of("KAAS", "SOK", "DELEN", "HONGER", "KOEKJE", "NEE", "MEER", "ZACHT");
    static final List<String> ETEN = List.of("KAAS", "HONGER", "KOEKJE", "MEER");

    public record Formulier(Kleur kleur, Vorm vorm, String woord) {
    }

    /** The extra rules, one more per form. */
    public enum Regel {
        /** Red only on Tuesday: on any other day a red box is IN BEHANDELING. */
        ROOD_DINSDAG,
        /** A star makes the word NIET RELEVANT. */
        STER_WOORD,
        /** On a green form the shape is always GOEDGEKEURD. */
        GROEN_VORM,
        /** A word with a K in it is always AFGEWEZEN. */
        K_WOORD,
        /** Blue and NEE: the colour box is GOEDGEKEURD (twice no is yes). */
        BLAUW_NEE,
        /** A triangle: the colour gets the same stamp as the shape. */
        DRIEHOEK_KLEUR,
        /** Never two the same stamps side by side: the right one of a pair becomes NIET RELEVANT (always applied last). */
        NIET_NAAST;

        public static final List<Regel> EXTRA = List.of(values());

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private Reglement() {
    }

    /** The order in which this match adds its rules. */
    public static List<Regel> volgorde(long seed) {
        List<Regel> l = new ArrayList<>(Regel.EXTRA);
        java.util.Collections.shuffle(l, new Random(seed));
        return l;
    }

    /** The right stamps for the three boxes under these extra rules (in the order they came) on this day. */
    public static Stempel[] juist(Formulier f, List<Regel> regels, DayOfWeek dag) {
        Stempel[] s = new Stempel[3];
        s[0] = switch (f.kleur()) {
            case GROEN -> Stempel.GOEDGEKEURD;
            case ROOD -> Stempel.AFGEWEZEN;
            case GEEL -> Stempel.IN_BEHANDELING;
            case BLAUW -> Stempel.NIET_RELEVANT;
        };
        s[1] = switch (f.vorm()) {
            case RONDJE -> Stempel.GOEDGEKEURD;
            case VIERKANT -> Stempel.AFGEWEZEN;
            case DRIEHOEK -> Stempel.IN_BEHANDELING;
            case STER -> Stempel.NIET_RELEVANT;
        };
        s[2] = ETEN.contains(f.woord()) ? Stempel.AFGEWEZEN : f.woord().equals("DELEN") || f.woord().equals("ZACHT") ? Stempel.IN_BEHANDELING
                : Stempel.NIET_RELEVANT;
        boolean naast = false;
        for (Regel r : regels) {
            switch (r) {
                case ROOD_DINSDAG -> {
                    if (f.kleur() == Kleur.ROOD && dag != DayOfWeek.TUESDAY) {
                        s[0] = Stempel.IN_BEHANDELING;
                    }
                }
                case STER_WOORD -> {
                    if (f.vorm() == Vorm.STER) {
                        s[2] = Stempel.NIET_RELEVANT;
                    }
                }
                case GROEN_VORM -> {
                    if (f.kleur() == Kleur.GROEN) {
                        s[1] = Stempel.GOEDGEKEURD;
                    }
                }
                case K_WOORD -> {
                    if (f.woord().contains("K")) {
                        s[2] = Stempel.AFGEWEZEN;
                    }
                }
                case BLAUW_NEE -> {
                    if (f.kleur() == Kleur.BLAUW && f.woord().equals("NEE")) {
                        s[0] = Stempel.GOEDGEKEURD;
                    }
                }
                case DRIEHOEK_KLEUR -> {
                    if (f.vorm() == Vorm.DRIEHOEK) {
                        s[0] = s[1];
                    }
                }
                case NIET_NAAST -> naast = true;
            }
        }
        if (naast) {
            for (int i = 1; i < 3; i++) {
                if (s[i] == s[i - 1]) {
                    s[i] = s[i] == Stempel.NIET_RELEVANT ? Stempel.IN_BEHANDELING : Stempel.NIET_RELEVANT;
                }
            }
        }
        return s;
    }

    /** A new form; often (6 in 10) one that the newest rule is about, so every rule matters. */
    public static Formulier nieuw(Random r, Regel nieuwste) {
        Kleur k = Kleur.values()[r.nextInt(4)];
        Vorm v = Vorm.values()[r.nextInt(4)];
        String w = WOORDEN.get(r.nextInt(WOORDEN.size()));
        if (nieuwste != null && r.nextInt(10) < 6) {
            switch (nieuwste) {
                case ROOD_DINSDAG -> k = Kleur.ROOD;
                case STER_WOORD -> v = Vorm.STER;
                case GROEN_VORM -> k = Kleur.GROEN;
                case K_WOORD -> w = List.of("KAAS", "SOK", "KOEKJE").get(r.nextInt(3));
                case BLAUW_NEE -> {
                    k = Kleur.BLAUW;
                    w = "NEE";
                }
                case DRIEHOEK_KLEUR -> v = Vorm.DRIEHOEK;
                case NIET_NAAST -> {
                    k = Kleur.GROEN;
                    v = Vorm.RONDJE;
                }
            }
        }
        return new Formulier(k, v, w);
    }
}
