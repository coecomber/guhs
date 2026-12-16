package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.guhscape.kern.GsPad;

/**
 * Guhscape golf 5: the reachability scan of the world (op command {@code /guhs guhscape wereld bereik [rauw|stapjes]}, game test
 * {@code GsStapjesGameTests}). With the walking rules of {@link GsPad} (straight steps, half steps only) it floods the world from the
 * respawn {@code start}: once on foot only, once also through the ways of the csv (ingang/uitgang/klimmen/boot, as {@link
 * GsOvergangen} pairs them; the second respawn {@code guhschool_start} is a start too). Then it reports, grouped per gebied (the
 * smallest of gebieden.csv that holds the column):
 * <ul>
 *   <li>the standable surfaces (a floor with room for the guh above it): <b>natuur</b> (grass, dirt, path, sand, gravel, moss, snow)
 *   and <b>vloer</b> (everything else: streets, floors, but also roofs and wall tops), how many are not reached;</li>
 *   <li>the <b>hard edges</b> ({@link GsPad.Raster#hardeRand}: a step refused only for being a full block) and how many of those lie
 *   between a reached and an unreached tile (the ones that shut something off);</li>
 *   <li>the plekken of the csv that are not reached (the tile of an NPC / monster or one next to it; for objects within 2 tiles; a boss:
 *   a tile in its arena), trees only counted;</li>
 *   <li>the fields of the monsters ({@code aantal;straal}): how much of the circle is reached.</li>
 * </ul>
 * It runs on any BlockGetter: {@link GsPakketBlik} (the package raw, or with the stapjes of the lader; the whole world at once,
 * nothing needs to be placed) or the real guhscape level (only what is placed).
 */
public final class GsBereik {
    private static final int[][] VIER = {{-1, 0}, {1, 0}, {0, 1}, {0, -1}};
    private static final Set<String> NATUUR = Set.of("grass_block", "dirt", "coarse_dirt", "rooted_dirt", "podzol", "mycelium", "dirt_path", "farmland",
            "mud", "packed_mud", "sand", "red_sand", "suspicious_sand", "gravel", "moss_block", "snow_block", "clay", "pale_moss_block");
    private static final Set<String> OVERGANG = Set.of("ingang", "uitgang", "klimmen", "boot");
    private static final int VERS = 200_000;

    private final BlockGetter b;
    private final GsWereldPakket p;
    private final int xa, za, xb, zb;
    private GsPad.Raster r;
    private int sindsVers;

    /** Per gebied: the counts (natuur, natuur not reached, vloer, vloer not reached, hard edges, hard edges on the border). */
    public static final class Telling {
        public int natuur, natuurWeg, natuurWegTeVoet, vloer, vloerWeg, randen, grensRanden;
        public final List<String> voorbeelden = new ArrayList<>();
        public final List<String> plekken = new ArrayList<>();
        public int bomen, bomenWeg;
    }

    /** The outcome. */
    public static final class Uitslag {
        public final String naam;
        public long teVoet, metOvergangen;
        public final Map<String, Telling> perGebied = new TreeMap<>();
        public final Telling totaal = new Telling();
        public final List<String> velden = new ArrayList<>();
        public int plekkenWeg, plekkenWegTeVoet, plekkenTotaal;

        Uitslag(String naam) {
            this.naam = naam;
        }

        public Telling gebied(String g) {
            return perGebied.computeIfAbsent(g, k -> new Telling());
        }

        /** The report (markdown). */
        public List<String> verslag() {
            List<String> l = new ArrayList<>();
            l.add("# Bereikbaarheid " + naam);
            l.add("");
            l.add("Tegels bereikt: te voet vanaf de respawn " + teVoet + ", met overgangen (ingang/uitgang/klimmen/boot) " + metOvergangen + ".");
            l.add("");
            l.add("**Totaal**: natuur-oppervlak " + totaal.natuur + ", onbereikbaar " + totaal.natuurWeg + " (te voet " + totaal.natuurWegTeVoet + "); vloer "
                    + totaal.vloer + ", onbereikbaar " + totaal.vloerWeg + " (ook daken en muurtoppen); harde 1-blok-randen " + totaal.randen
                    + ", waarvan op de grens bereikt/onbereikt " + totaal.grensRanden + "; plekken (geen bomen) onbereikbaar " + plekkenWeg + " van "
                    + plekkenTotaal + " (te voet " + plekkenWegTeVoet + "); bomen onbereikbaar " + totaal.bomenWeg + " van " + totaal.bomen + ".");
            l.add("");
            l.add("| gebied | natuur | natuur weg | vloer | vloer weg | harde randen | op de grens | plekken weg | bomen weg | voorbeeld-randen (laag -> hoog) |");
            l.add("|---|---|---|---|---|---|---|---|---|---|");
            for (Map.Entry<String, Telling> e : perGebied.entrySet()) {
                Telling t = e.getValue();
                if (t.natuurWeg == 0 && t.randen == 0 && t.plekken.isEmpty() && t.bomenWeg == 0) {
                    continue;
                }
                l.add("| " + e.getKey() + " | " + t.natuur + " | " + t.natuurWeg + " | " + t.vloer + " | " + t.vloerWeg + " | " + t.randen + " | " + t.grensRanden
                        + " | " + t.plekken.size() + " | " + t.bomenWeg + "/" + t.bomen + " | " + String.join(" ", t.voorbeelden) + " |");
            }
            l.add("");
            l.add("## Onbereikbare plekken (geen bomen)");
            for (Map.Entry<String, Telling> e : perGebied.entrySet()) {
                if (!e.getValue().plekken.isEmpty()) {
                    l.add("- **" + e.getKey() + "**: " + String.join(", ", e.getValue().plekken));
                }
            }
            l.add("");
            l.add("## Velden van monsters/dieren (aantal;straal) die niet helemaal bereikt worden");
            l.addAll(velden);
            return l;
        }

        /** A few lines for the chat / the log. */
        public List<String> kort() {
            List<String> l = new ArrayList<>();
            l.add(naam + ": natuur onbereikbaar " + totaal.natuurWeg + "/" + totaal.natuur + ", harde randen " + totaal.randen + " (grens " + totaal.grensRanden
                    + "), plekken weg " + plekkenWeg + "/" + plekkenTotaal + " (te voet " + plekkenWegTeVoet + "), bomen weg " + totaal.bomenWeg);
            return l;
        }

        /** Extra lines at the end of the report (the game test: the stapjes per gebied). */
        public final List<String> aanhangsel = new ArrayList<>();

        public void schrijf(Path pad) throws IOException {
            pad = pad.toAbsolutePath();
            Files.createDirectories(pad.getParent());
            List<String> l = verslag();
            l.addAll(aanhangsel);
            Files.write(pad, l, StandardCharsets.UTF_8);
        }
    }

    private GsBereik(BlockGetter b, GsWereldPakket p) {
        this.b = b;
        this.p = p;
        int[] raam = p.raam;
        xa = p.x0(raam[0]);
        za = p.z0(raam[1]);
        xb = p.x0(raam[2]) + p.maatX - 1;
        zb = p.z0(raam[3]) + p.maatZ - 1;
        r = new GsPad.Raster(b);
    }

    /** Scan the world b (the package p gives the frame, the plekken and the gebieden). */
    public static Uitslag scan(BlockGetter b, GsWereldPakket p, String naam) {
        return new GsBereik(b, p).doe(naam);
    }

    private Uitslag doe(String naam) {
        Uitslag u = new Uitslag(naam);
        GsPlek start = null, school = null;
        for (GsPlek pl : p.plekken) {
            if (pl.soort().equals("respawn")) {
                if (pl.id().equals("start") || start == null && !pl.id().contains("school")) {
                    start = pl;
                } else {
                    school = pl;
                }
            }
        }
        // 1. on foot from the respawn
        LongOpenHashSet voet = new LongOpenHashSet();
        LongArrayFIFOQueue rij = new LongArrayFIFOQueue();
        if (start != null) {
            zaai(start.voet(), 1, voet, rij);
        }
        vloed(voet, rij);
        u.teVoet = voet.size();
        // 2. also through the ways (and from the Guhschool respawn)
        LongOpenHashSet alles = new LongOpenHashSet(voet);
        if (school != null) {
            zaai(school.voet(), 1, alles, rij);
            vloed(alles, rij);
        }
        Set<GsPlek> gebruikt = new HashSet<>();
        boolean meer = true;
        while (meer) {
            meer = false;
            for (GsPlek pl : p.plekken) {
                if (!OVERGANG.contains(pl.soort()) || gebruikt.contains(pl) || GsOvergangen.isLanding(pl) || !bij(alles, pl.voet(), 1, -2, 3)) {
                    continue;
                }
                gebruikt.add(pl);
                GsPlek d = GsOvergangen.doel(pl);
                if (d != null) {
                    zaai(d.voet(), 2, alles, rij);
                    meer = true;
                }
            }
            vloed(alles, rij);
        }
        u.metOvergangen = alles.size();
        // 3. the surfaces and the hard edges, per gebied
        List<GsWereldPakket.Gebied> gebieden = new ArrayList<>(p.gebieden);
        gebieden.sort((g1, g2) -> Long.compare((long) (g1.x1() - g1.x0() + 1) * (g1.z1() - g1.z0() + 1), (long) (g2.x1() - g2.x0() + 1) * (g2.z1() - g2.z0() + 1)));
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (long c : p.cellen()) {
            int i = GsWereldPakket.celI(c), j = GsWereldPakket.celJ(c);
            if (!p.heeftStuk(i, j)) {
                continue;
            }
            r = new GsPad.Raster(b);
            int[] yy = GsStapjes.yBereik(p, i, j);
            for (int x = p.x0(i); x < p.x0(i) + p.maatX; x++) {
                for (int z = p.z0(j); z < p.z0(j) + p.maatZ; z++) {
                    Telling g = null;
                    for (int y : GsStapjes.tegels(r, b, x, z, yy[0], yy[1], m)) {
                        if (g == null) {
                            g = u.gebied(gebiedVan(gebieden, x, z));
                        }
                        BlockPos t = new BlockPos(x, y, z);
                        boolean weg = !alles.contains(t.asLong());
                        BlockState vloer = b.getBlockState(t.below());
                        boolean natuur = NATUUR.contains(BuiltInRegistries.BLOCK.getKey(vloer.getBlock()).getPath());
                        if (natuur) {
                            g.natuur++;
                            u.totaal.natuur++;
                            if (weg) {
                                g.natuurWeg++;
                                u.totaal.natuurWeg++;
                            }
                            if (!voet.contains(t.asLong())) {
                                g.natuurWegTeVoet++;
                                u.totaal.natuurWegTeVoet++;
                            }
                        } else {
                            g.vloer++;
                            u.totaal.vloer++;
                            if (weg) {
                                g.vloerWeg++;
                                u.totaal.vloerWeg++;
                            }
                        }
                        for (int[] d : VIER) {
                            BlockPos q = r.hardeRand(t, d[0], d[1]);
                            if (q == null || q.getY() <= y) {
                                continue;   // (each edge once: from its low side)
                            }
                            g.randen++;
                            u.totaal.randen++;
                            if (weg != !alles.contains(q.asLong())) {
                                g.grensRanden++;
                                u.totaal.grensRanden++;
                                if (g.voorbeelden.size() < 4) {
                                    g.voorbeelden.add(x + "," + y + "," + z + (weg ? "(weg)" : "") + "->" + q.getX() + "," + q.getY() + "," + q.getZ()
                                            + (weg ? "" : "(weg)"));
                                }
                            }
                        }
                    }
                }
            }
        }
        // 4. the plekken and the fields
        for (GsPlek pl : p.plekken) {
            if (OVERGANG.contains(pl.soort()) && GsOvergangen.isLanding(pl)) {
                continue;
            }
            Telling g = u.gebied(gebiedVan(gebieden, pl.x(), pl.z()));
            boolean ok;
            boolean okVoet;
            if (pl.soort().equals("baas") && pl.arena() != null) {
                ok = inArena(alles, pl);
                okVoet = inArena(voet, pl);
            } else {
                int straal = switch (pl.soort()) {
                    case "npc", "monster", "respawn" -> 1;
                    default -> 2;
                };
                ok = bij(alles, pl.voet(), straal, -2, 2);
                okVoet = bij(voet, pl.voet(), straal, -2, 2);
            }
            if (pl.soort().equals("boom")) {
                g.bomen++;
                u.totaal.bomen++;
                if (!ok) {
                    g.bomenWeg++;
                    u.totaal.bomenWeg++;
                }
                continue;
            }
            u.plekkenTotaal++;
            if (!ok) {
                u.plekkenWeg++;
                g.plekken.add(pl.soort() + " " + pl.id() + " (" + pl.x() + "," + pl.y() + "," + pl.z() + ")");
            }
            if (!okVoet) {
                u.plekkenWegTeVoet++;
            }
            if (pl.soort().equals("monster")) {
                int straal = pl.getal(1, 0);
                if (straal > 0) {
                    int[] v = veld(alles, pl, straal);
                    if (v[0] > 0 && v[1] < v[0]) {
                        u.velden.add("- " + pl.id() + " (" + pl.x() + "," + pl.y() + "," + pl.z() + ", straal " + straal + ") in "
                                + gebiedVan(gebieden, pl.x(), pl.z()) + ": " + v[1] + " van " + v[0] + " tegels bereikt (" + (100 * v[1] / v[0]) + "%)");
                    }
                }
            }
        }
        return u;
    }

    /** The share of a monster field that is reached: {standable tiles, reached}. */
    public int[] veld(LongOpenHashSet set, GsPlek pl, int straal) {
        int n = 0, ja = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = pl.x() - straal; x <= pl.x() + straal; x++) {
            for (int z = pl.z() - straal; z <= pl.z() + straal; z++) {
                if ((x - pl.x()) * (x - pl.x()) + (z - pl.z()) * (z - pl.z()) > straal * straal) {
                    continue;
                }
                for (int y : GsStapjes.tegels(r, b, x, z, pl.y() - 2, pl.y() + 4, m)) {
                    n++;
                    ja += set.contains(BlockPos.asLong(x, y, z)) ? 1 : 0;
                }
            }
        }
        return new int[] {n, ja};
    }

    private boolean inArena(LongOpenHashSet set, GsPlek pl) {
        int[] a = pl.arena();
        for (int x = a[0]; x <= a[2]; x++) {
            for (int z = a[1]; z <= a[3]; z++) {
                for (int y = pl.y() - 3; y <= pl.y() + 5; y++) {
                    if (set.contains(BlockPos.asLong(x, y, z))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean bij(LongOpenHashSet set, BlockPos v, int straal, int dy0, int dy1) {
        for (int dx = -straal; dx <= straal; dx++) {
            for (int dz = -straal; dz <= straal; dz++) {
                for (int dy = dy0; dy <= dy1; dy++) {
                    if (set.contains(BlockPos.asLong(v.getX() + dx, v.getY() + dy, v.getZ() + dz))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static String gebiedVan(List<GsWereldPakket.Gebied> gesorteerd, int x, int z) {
        for (GsWereldPakket.Gebied g : gesorteerd) {
            if (x >= g.x0() && x <= g.x1() && z >= g.z0() && z <= g.z1()) {
                return g.naam();
            }
        }
        return "(geen gebied)";
    }

    /** The standable tiles near v (straal around, y -1..+2) as starts. */
    private void zaai(BlockPos v, int straal, LongOpenHashSet set, LongArrayFIFOQueue rij) {
        for (int dx = -straal; dx <= straal; dx++) {
            for (int dz = -straal; dz <= straal; dz++) {
                for (int dy = -1; dy <= 2; dy++) {
                    BlockPos t = v.offset(dx, dy, dz);
                    if (binnen(t) && r.staanbaar(t) && set.add(t.asLong())) {
                        rij.enqueue(t.asLong());
                    }
                }
            }
        }
    }

    private boolean binnen(BlockPos t) {
        return t.getX() >= xa && t.getX() <= xb && t.getZ() >= za && t.getZ() <= zb;
    }

    private void vloed(LongOpenHashSet set, LongArrayFIFOQueue rij) {
        while (!rij.isEmpty()) {
            if (++sindsVers > VERS) {
                sindsVers = 0;
                r = new GsPad.Raster(b);   // (its caches would grow with the whole world)
            }
            BlockPos t = BlockPos.of(rij.dequeueLong());
            for (int[] d : VIER) {
                BlockPos q = r.stap(t, d[0], d[1]);
                if (q != null && binnen(q) && set.add(q.asLong())) {
                    rij.enqueue(q.asLong());
                }
            }
        }
    }

    @Nullable
    static Map<String, String> vergelijk(Uitslag voor, Uitslag na) {
        Map<String, String> l = new LinkedHashMap<>();
        for (Map.Entry<String, Telling> e : voor.perGebied.entrySet()) {
            Telling n = na.perGebied.get(e.getKey());
            if (n == null) {
                continue;
            }
            Telling v = e.getValue();
            if (v.natuurWeg != n.natuurWeg || v.randen != n.randen || v.plekken.size() != n.plekken.size()) {
                l.put(e.getKey(), "natuur weg " + v.natuurWeg + " -> " + n.natuurWeg + ", harde randen " + v.randen + " -> " + n.randen + " (grens " + v.grensRanden
                        + " -> " + n.grensRanden + "), plekken weg " + v.plekken.size() + " -> " + n.plekken.size() + ", bomen weg " + v.bomenWeg + " -> "
                        + n.bomenWeg);
            }
        }
        return l;
    }
}
