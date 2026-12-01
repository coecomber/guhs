import java.util.Locale;
import java.util.Random;

import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.indeling.VastelandVorm;

/** The reference for nevel.py (python tools/wiki_site/vadsrijk/nevel.py --java): the game's own GrauweNevel on sample points. */
public final class NevelDump {
    private static final int N = 3000;

    public static void main(String[] a) {
        GrauweNevel.OPEN = () -> 99;   // (every zone open: nevel.py's diepte; the map itself asks kaartdiepte(n))
        StringBuilder s = new StringBuilder();
        s.append("{\"paradijs_open\": ").append(GrauweNevel.PARADIJS_OPEN).append(", \"punten\": [\n");
        Random r = new Random(1150);
        for (int i = 0; i < N; i++) {
            // half of them round the open part, the rest over the whole mainland: x, z, depth, depth with the paradise open, ring, Keizer
            double x = i % 2 == 0 ? 3000.5 + r.nextInt(1800) : 3100.5 + r.nextInt(4200);
            double z = i % 2 == 0 ? -2899.5 + r.nextInt(2900) : -4399.5 + r.nextInt(4800);
            GrauweNevel.paradijsOpen = GrauweNevel.PARADIJS_OPEN;
            double d = GrauweNevel.diepte(x, z);
            GrauweNevel.paradijsOpen = true;
            double o = GrauweNevel.diepte(x, z);
            double[] g = VastelandVorm.ring(x, z);
            s.append(String.format(Locale.ROOT, "[%.1f,%.1f,%.4f,%.4f,%.4f,%.4f,%.4f,%d]%s\n", x, z, Math.max(d, -2e9), Math.max(o, -2e9),
                    g[0], g[1], g[2], VastelandVorm.inKeizer(x, z) ? 1 : 0, i < N - 1 ? "," : ""));
        }
        System.out.print(s.append("]}\n"));
    }
}
