package nl.juiced.guhs.feature.vadsrijk.zone8.wapen;

/** Verfje's example, on the sheet when you start: a sandwich on a blue shield. Trace it, or rub it out. */
public final class Boterham {
    private static final int BLAUW = 0xFF6FB6DE, BLAUW_D = 0xFF5AA0CB, KORST = 0xFFA86A34, KORST_D = 0xFF7E4A22, BROOD = 0xFFF3D7A2, BROOD_L = 0xFFFBE9C4,
            BOTER = 0xFFFFE27A, HAGEL = 0xFF5B3520, HAGEL_R = 0xFFE0569B;

    private Boterham() {
    }

    public static int[] teken() {
        int n = Wapen.N;
        int[] px = new int[n * n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                px[y * n + x] = (x / 4 + y / 4) % 2 == 0 ? BLAUW : BLAUW_D;
                int d = diepte(x, y);
                if (d > 0) {
                    px[y * n + x] = d == 1 ? KORST_D : d == 2 ? KORST : y < 14 ? BROOD_L : BROOD;
                }
                if (d > 3) {
                    px[y * n + x] = BOTER;
                    int k = (x * 7 + y * 5) % 13;
                    if (k == 0 || k == 6) {
                        px[y * n + x] = k == 0 ? HAGEL : HAGEL_R;
                    }
                }
            }
        }
        return px;
    }

    /** How deep inside the slice of bread (0 = outside). */
    private static int diepte(int x, int y) {
        for (int d = 4; d > 0; d--) {
            int r = d - 1;
            double cx = Math.abs(x - 15.5);
            boolean kop = y >= 6 + r && y < 14 && (cx - 5) * (cx - 5) + (y - 11.5) * (y - 11.5) < (6 - r) * (6 - r) || y >= 6 + r && y < 14 && cx < 5 - r;
            boolean lijf = y >= 12 && y < 26 - r && cx < 9 - r;
            if (kop || lijf) {
                return d;
            }
        }
        return 0;
    }
}
