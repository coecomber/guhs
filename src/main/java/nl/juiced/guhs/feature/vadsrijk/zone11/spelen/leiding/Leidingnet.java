package nl.juiced.guhs.feature.vadsrijk.zone11.spelen.leiding;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The puzzle of De Leidingpuzzel without a world (SPELEN11 8.2): an n x n panel of pipe pieces. Water comes in from the left of row
 * {@link #bron} and must leave on the right of row {@link #doel}. Directions as the player sees the panel: 0 up, 1 right, 2 down, 3 left
 * (bits 1, 2, 4, 8); a turn is a quarter clockwise. Made from a seed (the same puzzle for everyone on a day), always solvable: a random path
 * from the source to the drain, its pieces fitting that path, the rest of the panel random, every piece turned at random.
 */
public final class Leidingnet {
    /** The kinds of piece and their openings unturned. */
    public enum Stuk {
        RECHT(0b0101), BOCHT(0b0011), T(0b1110), KRUIS(0b1111);

        public final int gaten;

        Stuk(int gaten) {
            this.gaten = gaten;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final int BOVEN = 1, RECHTS = 2, ONDER = 4, LINKS = 8;
    private static final int[] DR = {-1, 0, 1, 0}, DC = {0, 1, 0, -1};

    public final int n, bron, doel;
    public final Stuk[] stuk;
    /** Quarter turns clockwise now (0..3). */
    public final int[] draai;
    /** The pieces on the made path (any piece may help, these surely do). */
    public final boolean[] pad;
    /** The made path in order, from the source. */
    final int[] weg;
    /** Turns that surely suffice (each path piece the shortest way round to a fitting turn); the best play may need fewer. */
    public final int minimaal;

    private Leidingnet(int n, int bron, int doel, Stuk[] stuk, int[] draai, boolean[] pad, int[] weg, int minimaal) {
        this.n = n;
        this.weg = weg;
        this.bron = bron;
        this.doel = doel;
        this.stuk = stuk;
        this.draai = draai;
        this.pad = pad;
        this.minimaal = minimaal;
    }

    public static int draai(int gaten, int keer) {
        keer = Math.floorMod(keer, 4);
        return (gaten << keer | gaten >> (4 - keer)) & 15;
    }

    /** The openings of piece i as it stands now. */
    public int gaten(int i) {
        return draai(stuk[i].gaten, draai[i]);
    }

    public int index(int r, int c) {
        return r * n + c;
    }

    /**
     * A new puzzle. {@code teDraaien} {@literal >} 0: only that many path pieces stand wrong (hq06: "zet drie buisstukken om"), the rest of
     * the path is right; 0 = everything turned at random.
     */
    public static Leidingnet maak(int n, long seed, int teDraaien) {
        Leidingnet net = null;
        for (int poging = 0; poging < 40; poging++) {   // (a lucky leak through the random part solves it already: the next try)
            net = maakEen(n, seed + poging * 1_000_003L, teDraaien);
            if (!net.opgelost()) {
                return net;
            }
        }
        return net;
    }

    private static Leidingnet maakEen(int n, long seed, int teDraaien) {
        Random r = new Random(seed);
        int bron = 1 + r.nextInt(n - 2), doel = 1 + r.nextInt(n - 2);
        List<Integer> weg = null;
        for (int poging = 0; weg == null && poging < 50; poging++) {
            weg = zoekPad(n, bron, doel, r, poging < 40);
        }
        if (weg == null) {   // (never: a straight row and a column always fit)
            weg = new ArrayList<>();
            for (int c = 0; c < n; c++) {
                weg.add(bron * n + c);
            }
            int c = n - 1;
            for (int rr = bron; rr != doel; rr += Integer.signum(doel - bron)) {
                weg.add((rr + Integer.signum(doel - bron)) * n + c);
            }
        }
        Stuk[] stuk = new Stuk[n * n];
        int[] goed = new int[n * n], draai = new int[n * n];
        boolean[] pad = new boolean[n * n];
        int[] nodig = new int[n * n];
        for (int k = 0; k < weg.size(); k++) {
            int i = weg.get(k);
            int in = k == 0 ? 3 : richting(n, i, weg.get(k - 1));
            int uit = k == weg.size() - 1 ? 1 : richting(n, i, weg.get(k + 1));
            nodig[i] = 1 << in | 1 << uit;
            pad[i] = true;
            Stuk s = (in + 2) % 4 == uit ? Stuk.RECHT : Stuk.BOCHT;
            int x = r.nextInt(10);
            if (x == 0) {
                s = Stuk.KRUIS;
            } else if (x <= 2) {
                s = Stuk.T;
            }
            stuk[i] = s;
            goed[i] = passend(s, nodig[i], r);
        }
        Stuk[] alle = Stuk.values();
        for (int i = 0; i < n * n; i++) {
            if (stuk[i] == null) {
                int x = r.nextInt(10);
                stuk[i] = x < 4 ? Stuk.BOCHT : x < 7 ? Stuk.RECHT : x < 9 ? Stuk.T : alle[3];
                goed[i] = r.nextInt(4);
            }
        }
        if (teDraaien > 0) {
            System.arraycopy(goed, 0, draai, 0, draai.length);
            for (int i = 0; i < n * n; i++) {
                if (!pad[i]) {
                    draai[i] = r.nextInt(4);
                }
            }
            List<Integer> kies = new ArrayList<>();
            for (int i : weg) {
                if (stuk[i] != Stuk.KRUIS) {
                    kies.add(i);
                }
            }
            Collections.shuffle(kies, r);
            for (int k = 0; k < Math.min(teDraaien, kies.size()); k++) {
                int i = kies.get(k);
                draai[i] = scheef(stuk[i], nodig[i], r);
            }
        } else {
            for (int i = 0; i < n * n; i++) {
                draai[i] = r.nextInt(4);
            }
            int fout = 0;
            for (int i : weg) {
                if (!past(stuk[i], draai[i], nodig[i])) {
                    fout++;
                }
            }
            if (fout < Math.max(3, weg.size() / 2)) {   // (enough to do: at least half the path stands wrong)
                for (int i : weg) {
                    if (fout >= Math.max(3, weg.size() / 2)) {
                        break;
                    }
                    if (stuk[i] != Stuk.KRUIS && past(stuk[i], draai[i], nodig[i])) {
                        draai[i] = scheef(stuk[i], nodig[i], r);
                        fout++;
                    }
                }
            }
        }
        int[] volgorde = weg.stream().mapToInt(Integer::intValue).toArray();
        int min = 0;
        for (int i : weg) {
            min += kortste(stuk[i], draai[i], nodig[i]);
        }
        return new Leidingnet(n, bron, doel, stuk, draai, pad, volgorde, Math.max(1, min));
    }

    /** A self-avoiding walk from (bron, 0) to (doel, n-1), wandering a little. */
    private static List<Integer> zoekPad(int n, int bron, int doel, Random r, boolean dwalen) {
        int start = bron * n, eind = doel * n + n - 1;
        List<Integer> weg = new ArrayList<>();
        boolean[] bezocht = new boolean[n * n];
        if (dfs(n, start, eind, r, weg, bezocht, dwalen, new int[] {0})) {
            return weg;
        }
        return null;
    }

    private static boolean dfs(int n, int i, int eind, Random r, List<Integer> weg, boolean[] bezocht, boolean dwalen, int[] tel) {
        if (++tel[0] > 20000) {
            return false;
        }
        weg.add(i);
        bezocht[i] = true;
        if (i == eind) {
            return true;
        }
        Integer[] rr = {0, 1, 2, 3};
        Collections.shuffle(Arrays.asList(rr), r);
        if (!dwalen) {
            Arrays.sort(rr, (a, b) -> Integer.compare(b == 1 ? 1 : 0, a == 1 ? 1 : 0));   // (right first)
        }
        for (int d : rr) {
            int nr = i / n + DR[d], nc = i % n + DC[d];
            if (nr < 0 || nc < 0 || nr >= n || nc >= n) {
                continue;
            }
            int j = nr * n + nc;
            if (bezocht[j] || dwalen && weg.size() > n * n * 0.6 && j != eind && nc < i % n) {
                continue;
            }
            if (dfs(n, j, eind, r, weg, bezocht, dwalen, tel)) {
                return true;
            }
        }
        weg.remove(weg.size() - 1);
        bezocht[i] = false;
        return false;
    }

    private static int richting(int n, int van, int naar) {
        int dr = naar / n - van / n, dc = naar % n - van % n;
        return dr < 0 ? 0 : dc > 0 ? 1 : dr > 0 ? 2 : 3;
    }

    static boolean past(Stuk s, int keer, int nodig) {
        return (draai(s.gaten, keer) & nodig) == nodig;
    }

    private static int passend(Stuk s, int nodig, Random r) {
        List<Integer> l = new ArrayList<>();
        for (int k = 0; k < 4; k++) {
            if (past(s, k, nodig)) {
                l.add(k);
            }
        }
        return l.get(r.nextInt(l.size()));
    }

    private static int scheef(Stuk s, int nodig, Random r) {
        List<Integer> l = new ArrayList<>();
        for (int k = 0; k < 4; k++) {
            if (!past(s, k, nodig)) {
                l.add(k);
            }
        }
        return l.isEmpty() ? 0 : l.get(r.nextInt(l.size()));
    }

    /** The fewest quarter turns (either way round) from {@code keer} to a turn that fits. */
    static int kortste(Stuk s, int keer, int nodig) {
        int best = 4;
        for (int k = 0; k < 4; k++) {
            if (past(s, k, nodig)) {
                int d = Math.floorMod(k - keer, 4);
                best = Math.min(best, Math.min(d, 4 - d));
            }
        }
        return best == 4 ? 0 : best;
    }

    // ---- playing -------------------------------------------------------------------------------------------------------------------

    /** Turns piece i a quarter (1 clockwise, -1 the other way). */
    public void draaiStuk(int i, int richting) {
        draai[i] = Math.floorMod(draai[i] + richting, 4);
    }

    /** Where the water gets to now, from the source (true per piece). */
    public boolean[] nat() {
        boolean[] nat = new boolean[n * n];
        int start = index(bron, 0);
        if ((gaten(start) & LINKS) == 0) {
            return nat;
        }
        ArrayDeque<Integer> rij = new ArrayDeque<>();
        rij.add(start);
        nat[start] = true;
        while (!rij.isEmpty()) {
            int i = rij.poll(), g = gaten(i);
            for (int d = 0; d < 4; d++) {
                if ((g & 1 << d) == 0) {
                    continue;
                }
                int nr = i / n + DR[d], nc = i % n + DC[d];
                if (nr < 0 || nc < 0 || nr >= n || nc >= n) {
                    continue;
                }
                int j = nr * n + nc;
                if (!nat[j] && (gaten(j) & 1 << (d + 2) % 4) != 0) {
                    nat[j] = true;
                    rij.add(j);
                }
            }
        }
        return nat;
    }

    /** Does the water come out on the right of the drain's row? */
    public boolean opgelost() {
        int eind = index(doel, n - 1);
        return nat()[eind] && (gaten(eind) & RECHTS) != 0;
    }

    /** (tests) the turns that make the made path fit, each the shortest way (one per path piece, -1/1 steps). */
    public List<int[]> oplossing() {
        List<int[]> l = new ArrayList<>();
        int[] kopie = draai.clone();
        // walk the path again from the source: the piece's needed openings follow from its neighbours on the path
        List<Integer> weg = padVolgorde();
        for (int k = 0; k < weg.size(); k++) {
            int i = weg.get(k);
            int in = k == 0 ? 3 : richting(n, i, weg.get(k - 1));
            int uit = k == weg.size() - 1 ? 1 : richting(n, i, weg.get(k + 1));
            int nodig = 1 << in | 1 << uit, best = -1, bestD = 9;
            for (int t = 0; t < 4; t++) {
                if (past(stuk[i], t, nodig)) {
                    int d = Math.floorMod(t - kopie[i], 4);
                    int s = d <= 2 ? d : d - 4;
                    if (Math.abs(s) < bestD) {
                        bestD = Math.abs(s);
                        best = s;
                    }
                }
            }
            for (int s = 0; s < Math.abs(best); s++) {
                l.add(new int[] {i, Integer.signum(best)});
            }
        }
        return l;
    }

    /** The made path in order (from the source). */
    List<Integer> padVolgorde() {
        List<Integer> l = new ArrayList<>();
        for (int i : weg) {
            l.add(i);
        }
        return l;
    }

    /** How many path pieces stand wrong now. */
    public int fout() {
        int f = 0;
        List<Integer> weg = padVolgorde();
        for (int k = 0; k < weg.size(); k++) {
            int i = weg.get(k);
            int in = k == 0 ? 3 : richting(n, i, weg.get(k - 1));
            int uit = k == weg.size() - 1 ? 1 : richting(n, i, weg.get(k + 1));
            if (!past(stuk[i], draai[i], 1 << in | 1 << uit)) {
                f++;
            }
        }
        return f;
    }
}
