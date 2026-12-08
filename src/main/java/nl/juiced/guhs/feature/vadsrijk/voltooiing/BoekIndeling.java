package nl.juiced.guhs.feature.vadsrijk.voltooiing;

import java.util.ArrayList;
import java.util.List;

/**
 * Round 3 (Ronde 19, "Verkenningsboek"): the left-hand zone list of the book, side-neutral so a gametest can check it. The zones go
 * in two groups, "De eilanden" (1-5) and "Het vasteland" (6-{@value #MAX_ZONE}); a zone without a book yet is a grey placeholder
 * ("???"), so the list already shows how it scales. A no-man's-land book ({@code zone6_niemandsland}, see NiemandslandBoek) is an
 * indented sub-row right under its zone; Het Piep Paradijs ({@link #ERNA}) is a row of its own after zone 7; every other book without a zone number (e.g. the Ambachten) goes under "Overig".
 */
public final class BoekIndeling {
    /** z11: the continent ends with zone 11 Het Keizerrijk (no "???" row 12 under "Het vasteland" any more). */
    public static final int EILANDEN = 5, MAX_ZONE = 11;
    /**
     * z11-contract: the numbered zones of the "Het vasteland" group, 6..{@value #MAX_ZONE}: the rows that count for Vahoegje's wings over the
     * mainland (BOUWPLAN11 6.1). Het Piep Paradijs ({@link #ERNA}, a row without a number) does NOT count (ronde 15); no-man's-land books
     * neither (they are sub-rows, not zones).
     */
    public static boolean vleugelZone(int n) {
        return n > EILANDEN && n <= MAX_ZONE;
    }
    public static final int KOP = 0, ZONE = 1, PLAATS = 2, SUB = 3;
    /** The end of a no-man's-land book's id. */
    public static final String NIEMANDSLAND = "_niemandsland";
    /** Piep-leven: books that are places of their own, not zones: shown as a row without a number right after this zone's rows. */
    public static final java.util.Map<String, Integer> ERNA = java.util.Map.of("zone_piep", 7);
    public static final String EILAND = "eilanden", VASTELAND = "vasteland", OVERIG = "overig";

    /**
     * One row: a group header ({@link #KOP}, {@code groep}), a real book ({@link #ZONE}, {@code index} into the book list, its
     * zone number or 0), a placeholder ({@link #PLAATS}, zone number {@code nr}) or the no-man's-land book of the zone above it
     * ({@link #SUB}, {@code index}, the number of that zone).
     */
    public record Rij(int soort, String groep, int index, int nr) {
    }

    private BoekIndeling() {
    }

    /** The zone number of a book id ("zone7" -> 7, "zone12" -> 12), 0 for other books. */
    public static int nr(String id) {
        if (!id.startsWith("zone") || id.length() < 5 || id.length() > 6) {
            return 0;
        }
        for (int i = 4; i < id.length(); i++) {
            if (!Character.isDigit(id.charAt(i))) {
                return 0;
            }
        }
        return Integer.parseInt(id.substring(4));
    }

    /** The zone a no-man's-land book belongs to ("zone6_niemandsland" -> 6), 0 for other books. */
    public static int ouder(String id) {
        return id.endsWith(NIEMANDSLAND) ? nr(id.substring(0, id.length() - NIEMANDSLAND.length())) : 0;
    }

    /** The rows for the books with these ids (in the order the server sent them). */
    public static List<Rij> rijen(List<String> ids) {
        List<Rij> l = new ArrayList<>();
        int max = MAX_ZONE;
        for (String id : ids) {
            max = Math.max(max, Math.max(nr(id), ouder(id)));
        }
        l.add(new Rij(KOP, EILAND, -1, 0));
        for (int n = 1; n <= max; n++) {
            if (n == EILANDEN + 1) {
                l.add(new Rij(KOP, VASTELAND, -1, 0));
            }
            int i = index(ids, n);
            l.add(i >= 0 ? new Rij(ZONE, n <= EILANDEN ? EILAND : VASTELAND, i, n) : new Rij(PLAATS, n <= EILANDEN ? EILAND : VASTELAND, -1, n));
            for (int j = 0; j < ids.size(); j++) {
                if (ouder(ids.get(j)) == n) {
                    l.add(new Rij(SUB, n <= EILANDEN ? EILAND : VASTELAND, j, n));
                }
            }
            for (int j = 0; j < ids.size(); j++) {
                if (ERNA.getOrDefault(ids.get(j), 0) == n) {
                    l.add(new Rij(ZONE, n <= EILANDEN ? EILAND : VASTELAND, j, 0));
                }
            }
        }
        boolean kop = false;
        for (int j = 0; j < ids.size(); j++) {
            if (nr(ids.get(j)) == 0 && ouder(ids.get(j)) == 0 && !ERNA.containsKey(ids.get(j))) {
                if (!kop) {
                    l.add(new Rij(KOP, OVERIG, -1, 0));
                    kop = true;
                }
                l.add(new Rij(ZONE, OVERIG, j, 0));
            }
        }
        return l;
    }

    private static int index(List<String> ids, int n) {
        for (int i = 0; i < ids.size(); i++) {
            if (nr(ids.get(i)) == n) {
                return i;
            }
        }
        return -1;
    }
}
