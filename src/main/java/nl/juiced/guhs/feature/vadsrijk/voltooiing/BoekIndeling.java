package nl.juiced.guhs.feature.vadsrijk.voltooiing;

import java.util.ArrayList;
import java.util.List;

/**
 * Round 3 (Ronde 19, "Verkenningsboek"): the left-hand zone list of the book, side-neutral so a gametest can check it. The zones go
 * in two groups, "De eilanden" (1-5) and "Het vasteland" (6-{@value #MAX_ZONE}); a zone without a book yet is a grey placeholder
 * ("???"), so the list already shows how it scales. A no-man's-land book (id contains "niemandsland") goes in the mainland group
 * right after zone 6 (it lies between 6 and 7); every other book without a zone number (e.g. the Ambachten) goes under "Overig".
 */
public final class BoekIndeling {
    public static final int EILANDEN = 5, MAX_ZONE = 12;
    public static final int KOP = 0, ZONE = 1, PLAATS = 2;
    public static final String EILAND = "eilanden", VASTELAND = "vasteland", OVERIG = "overig";

    /**
     * One row: a group header ({@link #KOP}, {@code groep}), a real book ({@link #ZONE}, {@code index} into the book list, its
     * zone number or 0) or a placeholder ({@link #PLAATS}, zone number {@code nr}).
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

    /** The rows for the books with these ids (in the order the server sent them). */
    public static List<Rij> rijen(List<String> ids) {
        List<Rij> l = new ArrayList<>();
        int max = MAX_ZONE;
        for (String id : ids) {
            max = Math.max(max, nr(id));
        }
        l.add(new Rij(KOP, EILAND, -1, 0));
        for (int n = 1; n <= max; n++) {
            if (n == EILANDEN + 1) {
                l.add(new Rij(KOP, VASTELAND, -1, 0));
            }
            int i = index(ids, n);
            l.add(i >= 0 ? new Rij(ZONE, n <= EILANDEN ? EILAND : VASTELAND, i, n) : new Rij(PLAATS, n <= EILANDEN ? EILAND : VASTELAND, -1, n));
            if (n == EILANDEN + 1) {
                for (int j = 0; j < ids.size(); j++) {
                    if (nr(ids.get(j)) == 0 && ids.get(j).contains("niemandsland")) {
                        l.add(new Rij(ZONE, VASTELAND, j, 0));
                    }
                }
            }
        }
        boolean kop = false;
        for (int j = 0; j < ids.size(); j++) {
            if (nr(ids.get(j)) == 0 && !ids.get(j).contains("niemandsland")) {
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
