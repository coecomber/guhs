package nl.juiced.guhs.feature.guhscape.gebied;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;
import nl.juiced.guhs.feature.guhscape.wereld.GsTestgebied;

/**
 * Guhscape golf 3 (wereldbeeld): the regions ("gebieden") and spots ("plekken") of Oud-Guhland, common code (the client shows the
 * zone name under the minimap and a title when you walk into a new region; the server may use the same list later).
 * <ul>
 *   <li>the 5 regions of KAART.md + the Guhschool island (map frames, world = map + {@link GsStad#wereldX0}/{@code Z0}); only
 *   Knabbelstede is built so far;</li>
 *   <li>the spots of Knabbelstede after the <b>built</b> town (tools/guhscape/stad/ks_scene.py, scene coordinates + the town's
 *   origin, so they move with it);</li>
 *   <li>the POC test area (around 0,64,0) and the ritme-arena (agent ritme's slots at x/z 24000+).</li>
 * </ul>
 * <b>Adding</b> (another slice, from common code at start-up, so client and server agree):
 * <pre>GsGebieden.voegToe(new GsZone("snorrehaven", GsZone.Soort.PLEK, "gui.guhs.guhscape.gebied.snorrehaven", x0, z0, x1, z1, 0));</pre>
 */
public final class GsGebieden {
    private static final String K = "gui.guhs.guhscape.gebied.";
    private static final List<GsZone> ZONES = new CopyOnWriteArrayList<>(standaard());

    private GsGebieden() {
    }

    private static GsZone gebied(String id, int x0, int z0, int x1, int z1, int prio) {
        int ox = GsStad.wereldX0, oz = GsStad.wereldZ0;
        return new GsZone(id, GsZone.Soort.GEBIED, K + id, x0 + ox, z0 + oz, x1 + ox, z1 + oz, prio);
    }

    /** A spot of Knabbelstede in scene coordinates (0..149, as in ks_scene.py). */
    private static GsZone ks(String id, int x0, int z0, int x1, int z1, int prio) {
        BlockPos o = GsStad.oorsprong();
        return new GsZone(id, GsZone.Soort.PLEK, K + id, o.getX() + x0, o.getZ() + z0, o.getX() + x1, o.getZ() + z1, prio);
    }

    private static List<GsZone> standaard() {
        List<GsZone> l = new ArrayList<>();
        // the regions (KAART.md map frames; where they overlap the smaller / higher one wins)
        l.add(gebied("knabbelstede", 580, 390, 850, 740, 2));
        l.add(gebied("tikkerdam", 288, 386, 568, 790, 1));
        l.add(gebied("knorrewoud", 0, 36, 706, 640, 0));
        l.add(gebied("zilte_kust", 700, 40, 1000, 810, 0));
        l.add(gebied("dorre_rand", 0, 630, 700, 1000, 0));
        l.add(gebied("guhschool", 855, 821, 955, 903, 3));
        // the POC test area and the ritme-arena (agent ritme: slots from x/z 24000, 64 apart; a wide frame round all of them)
        int h = GsTestgebied.HALF + 2;
        l.add(new GsZone("testgebied", GsZone.Soort.GEBIED, K + "testgebied", -h, -h, h, h, 5));
        l.add(new GsZone("ritme_arena", GsZone.Soort.GEBIED, K + "ritme_arena", 23900, 23900, 24620, 24620, 5));
        l.add(new GsZone("tg_loket", GsZone.Soort.PLEK, K + "tg_loket", GsTestgebied.LOKET_X0 - 1, GsTestgebied.LOKET_Z - 2,
                GsTestgebied.LOKET_X1 + 1, GsTestgebied.LOKET_Z + 2, 0));
        BlockPos hok = GsTestgebied.HOK;
        int r = GsTestgebied.HOK_STRAAL + 1;
        l.add(new GsZone("tg_kippenhok", GsZone.Soort.PLEK, K + "tg_kippenhok", hok.getX() - r, hok.getZ() - r, hok.getX() + r, hok.getZ() + r, 0));
        // Knabbelstede (the built town; scene x east, z south; NAMEN.md names)
        l.add(ks("hertogsburcht", 98, 30, 131, 61, 0));       // castle island with the moat and the drawbridge
        l.add(ks("kippenhof", 76, 48, 90, 57, 0));
        l.add(ks("kookhuis", 75, 59, 89, 68, 0));
        l.add(ks("plein", 73, 69, 95, 87, 0));                 // the square with the well and the market stalls
        l.add(ks("alles_en_nog_wat", 93, 71, 105, 83, 0));
        l.add(ks("smidse", 115, 72, 124, 80, 0));
        l.add(ks("herberg", 88, 94, 97, 104, 0));
        l.add(ks("kerkje", 51, 87, 71, 108, 0));               // church, tower and churchyard
        l.add(ks("terugvindhuisje", 56, 109, 66, 118, 0));
        l.add(ks("moestuin", 99, 96, 108, 106, 0));
        l.add(ks("oefenveldje", 99, 112, 113, 122, 0));
        l.add(ks("molen", 35, 62, 48, 75, 0));                 // the water mill with its wheel in the inlet
        l.add(ks("graanvelden", 25, 80, 50, 106, 0));
        l.add(ks("koeienwei", 62, 3, 88, 18, 0));
        l.add(ks("schapenwei", 12, 22, 52, 46, 0));            // with the spinning hut and the shearing stall
        l.add(ks("hertogsbrug", 56, 37, 62, 58, 0));
        l.add(ks("steiger", 65, 32, 73, 47, 0));               // the jetty with the boat from the Guhschool island
        l.add(ks("oostweg", 104, 64, 149, 76, 0));
        l.add(ks("zuidweg", 80, 88, 90, 149, 0));
        l.add(ks("straatjes", 60, 58, 130, 135, -1));          // the rest of the town's core
        l.add(ks("knabbeloever", 0, 0, 60, 60, -2));           // the north bank: meadows and willows
        nl.juiced.guhs.feature.guhscape.wereld.lader.GsPlekken.gebieden(l);   // (golf 4 lader: gebieden.csv replaces the map zones in the world package's frame)
        return l;
    }

    /** Golf 4 lader: the standard list again (another world package; zones added by others since start-up are gone). */
    public static void herlaad() {
        List<GsZone> l = standaard();
        ZONES.clear();
        ZONES.addAll(l);
    }

    /** Adds a zone; one with the same id is replaced. */
    public static void voegToe(GsZone z) {
        ZONES.removeIf(a -> a.id().equals(z.id()));
        ZONES.add(z);
    }

    public static void verwijder(String id) {
        ZONES.removeIf(a -> a.id().equals(id));
    }

    public static List<GsZone> alle() {
        return List.copyOf(ZONES);
    }

    /** The region at this block, or null (outside every region). */
    @Nullable
    public static GsZone gebied(BlockPos p) {
        return op(p, GsZone.Soort.GEBIED);
    }

    /** The spot at this block, or null. */
    @Nullable
    public static GsZone plek(BlockPos p) {
        return op(p, GsZone.Soort.PLEK);
    }

    @Nullable
    private static GsZone op(BlockPos p, GsZone.Soort soort) {
        GsZone beste = null;
        for (GsZone z : ZONES) {
            if (z.soort() == soort && z.bevat(p) && (beste == null || z.prioriteit() > beste.prioriteit()
                    || z.prioriteit() == beste.prioriteit() && z.oppervlak() < beste.oppervlak())) {
                beste = z;
            }
        }
        return beste;
    }
}
