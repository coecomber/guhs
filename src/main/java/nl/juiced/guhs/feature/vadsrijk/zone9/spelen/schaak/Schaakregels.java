package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.schaak;

import java.util.ArrayList;
import java.util.List;

/**
 * Just enough chess for the puzzles (no castling, no en passant, a pawn that arrives becomes a queen): a board is char[64], square 0 = a1,
 * 7 = h1, 63 = h8; white pieces are capitals, 0 = empty. The same rules as tools/vadsrijk/zone9/schaakkeur.py.
 */
public final class Schaakregels {
    private static final int[][] RECHT = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}, SCHUIN = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final int[][] PAARD = {{1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}};

    /** From and to. */
    public record Zet(int van, int naar) {
        public static Zet van(String s) {
            return new Zet(vak(s.substring(0, 2)), vak(s.substring(2, 4)));
        }

        @Override
        public String toString() {
            return naam(van) + naam(naar);
        }
    }

    private Schaakregels() {
    }

    public static int vak(String s) {
        return s.charAt(0) - 'a' + 8 * (s.charAt(1) - '1');
    }

    public static String naam(int v) {
        return "" + (char) ('a' + v % 8) + (char) ('1' + v / 8);
    }

    public static boolean wit(char c) {
        return c >= 'A' && c <= 'Z';
    }

    static int zoek(char[] b, char c) {
        for (int i = 0; i < 64; i++) {
            if (b[i] == c) {
                return i;
            }
        }
        return -1;
    }

    /** Is square v attacked by this side? */
    public static boolean aangevallen(char[] b, int v, boolean doorWit) {
        int x = v % 8, y = v / 8;
        for (int[] d : PAARD) {
            if (is(b, x + d[0], y + d[1], doorWit ? 'N' : 'n')) {
                return true;
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if ((dx != 0 || dy != 0) && is(b, x + dx, y + dy, doorWit ? 'K' : 'k')) {
                    return true;
                }
            }
        }
        int py = y + (doorWit ? -1 : 1);
        char pion = doorWit ? 'P' : 'p';
        if (is(b, x - 1, py, pion) || is(b, x + 1, py, pion)) {
            return true;
        }
        return straal(b, x, y, RECHT, doorWit ? 'R' : 'r', doorWit ? 'Q' : 'q') || straal(b, x, y, SCHUIN, doorWit ? 'B' : 'b', doorWit ? 'Q' : 'q');
    }

    private static boolean is(char[] b, int x, int y, char c) {
        return x >= 0 && x < 8 && y >= 0 && y < 8 && b[x + 8 * y] == c;
    }

    private static boolean straal(char[] b, int x, int y, int[][] richting, char c1, char c2) {
        for (int[] d : richting) {
            for (int i = x + d[0], j = y + d[1]; i >= 0 && i < 8 && j >= 0 && j < 8; i += d[0], j += d[1]) {
                char c = b[i + 8 * j];
                if (c != 0) {
                    if (c == c1 || c == c2) {
                        return true;
                    }
                    break;
                }
            }
        }
        return false;
    }

    public static boolean schaak(char[] b, boolean wit) {
        int k = zoek(b, wit ? 'K' : 'k');
        return k >= 0 && aangevallen(b, k, !wit);
    }

    /** The board after a move. */
    public static char[] doe(char[] b, Zet z) {
        char[] c = b.clone();
        char s = c[z.van()];
        c[z.van()] = 0;
        c[z.naar()] = s == 'P' && z.naar() >= 56 ? 'Q' : s == 'p' && z.naar() < 8 ? 'q' : s;
        return c;
    }

    /** All legal moves of one side. */
    public static List<Zet> zetten(char[] b, boolean wit) {
        List<Zet> l = new ArrayList<>();
        for (int v = 0; v < 64; v++) {
            char s = b[v];
            if (s == 0 || wit(s) != wit) {
                continue;
            }
            int x = v % 8, y = v / 8;
            switch (Character.toUpperCase(s)) {
                case 'P' -> {
                    int d = wit ? 1 : -1;
                    if (vrij(b, x, y + d)) {
                        l.add(new Zet(v, v + 8 * d));
                        if (y == (wit ? 1 : 6) && vrij(b, x, y + 2 * d)) {
                            l.add(new Zet(v, v + 16 * d));
                        }
                    }
                    for (int dx = -1; dx <= 1; dx += 2) {
                        if (x + dx >= 0 && x + dx < 8 && y + d >= 0 && y + d < 8 && b[v + 8 * d + dx] != 0 && wit(b[v + 8 * d + dx]) != wit) {
                            l.add(new Zet(v, v + 8 * d + dx));
                        }
                    }
                }
                case 'N' -> stap(b, l, v, wit, PAARD);
                case 'K' -> {
                    stap(b, l, v, wit, RECHT);
                    stap(b, l, v, wit, SCHUIN);
                }
                case 'R' -> glij(b, l, v, wit, RECHT);
                case 'B' -> glij(b, l, v, wit, SCHUIN);
                default -> {
                    glij(b, l, v, wit, RECHT);
                    glij(b, l, v, wit, SCHUIN);
                }
            }
        }
        l.removeIf(z -> schaak(doe(b, z), wit));
        return l;
    }

    private static boolean vrij(char[] b, int x, int y) {
        return y >= 0 && y < 8 && b[x + 8 * y] == 0;
    }

    private static void stap(char[] b, List<Zet> l, int v, boolean wit, int[][] richting) {
        for (int[] d : richting) {
            int i = v % 8 + d[0], j = v / 8 + d[1];
            if (i >= 0 && i < 8 && j >= 0 && j < 8 && (b[i + 8 * j] == 0 || wit(b[i + 8 * j]) != wit)) {
                l.add(new Zet(v, i + 8 * j));
            }
        }
    }

    private static void glij(char[] b, List<Zet> l, int v, boolean wit, int[][] richting) {
        for (int[] d : richting) {
            for (int i = v % 8 + d[0], j = v / 8 + d[1]; i >= 0 && i < 8 && j >= 0 && j < 8; i += d[0], j += d[1]) {
                char c = b[i + 8 * j];
                if (c != 0 && wit(c) == wit) {
                    break;
                }
                l.add(new Zet(v, i + 8 * j));
                if (c != 0) {
                    break;
                }
            }
        }
    }

    /** Is this side mated (it is its turn)? */
    public static boolean mat(char[] b, boolean wit) {
        return schaak(b, wit) && zetten(b, wit).isEmpty();
    }

    /** White's moves that mate at once. */
    public static List<Zet> matzetten(char[] b) {
        List<Zet> l = zetten(b, true);
        l.removeIf(z -> !mat(doe(b, z), false));
        return l;
    }

    /** White's first moves that mate in two whatever black does. */
    public static List<Zet> matInTwee(char[] b) {
        List<Zet> l = zetten(b, true);
        l.removeIf(z -> {
            char[] c = doe(b, z);
            List<Zet> antw = zetten(c, false);
            return antw.isEmpty() || antw.stream().anyMatch(a -> matzetten(doe(c, a)).isEmpty());
        });
        return l;
    }
}
