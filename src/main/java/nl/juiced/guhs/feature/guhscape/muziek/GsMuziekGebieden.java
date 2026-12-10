package nl.juiced.guhs.feature.guhscape.muziek;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.guhscape.stad.GsKnabbelstedeData;
import nl.juiced.guhs.feature.guhscape.stad.GsStad;
import nl.juiced.guhs.feature.guhscape.wereld.GsTestgebied;

/**
 * The music areas of Oud-Guhland (common code: the server unlocks with it, the client picks the track in Automatisch mode with
 * the same list, so both always agree).
 * <p>
 * <b>Adding an area</b> (e.g. when the real Knabbelstede is built): one line in {@link #STANDAARD}, or from code at start-up
 * <pre>GsMuziekGebieden.voegToe(new GsMuziekGebied("knabbelstede", GsMuziekNummer.KNABBELSTEDE, x0, z0, x1, z1));</pre>
 * (both sides must add it: put it in common code, not only on the server). Tile coordinates = block x/z in {@code guhs:guhscape}.
 */
public final class GsMuziekGebieden {
    /** The areas known at start-up: the built Knabbelstede (its 150x150 scene + the grass ring) and the POC test area (around 0,64,0). */
    private static final List<GsMuziekGebied> STANDAARD = List.of(
            new GsMuziekGebied("knabbelstede", GsMuziekNummer.KNABBELSTEDE,
                    GsStad.oorsprong().getX() - GsStad.ROK, GsStad.oorsprong().getZ() - GsStad.ROK,
                    GsStad.oorsprong().getX() + GsKnabbelstedeData.BREED - 1 + GsStad.ROK,
                    GsStad.oorsprong().getZ() + GsKnabbelstedeData.DIEP - 1 + GsStad.ROK),
            new GsMuziekGebied("poc_testgebied", GsMuziekNummer.KNABBELSTEDE,
                    -GsTestgebied.HALF - 2, -GsTestgebied.HALF - 2, GsTestgebied.HALF + 1, GsTestgebied.HALF + 1));

    private static final List<GsMuziekGebied> GEBIEDEN = new CopyOnWriteArrayList<>(STANDAARD);

    private GsMuziekGebieden() {
    }

    /** Adds an area; one with the same id is replaced. */
    public static void voegToe(GsMuziekGebied g) {
        GEBIEDEN.removeIf(a -> a.id().equals(g.id()));
        GEBIEDEN.add(g);
    }

    public static void verwijder(String id) {
        GEBIEDEN.removeIf(a -> a.id().equals(id));
    }

    public static List<GsMuziekGebied> alle() {
        return List.copyOf(GEBIEDEN);
    }

    /** The area at this block (highest priority, then the smallest), or null (outside every area). */
    @Nullable
    public static GsMuziekGebied op(BlockPos p) {
        GsMuziekGebied beste = null;
        for (GsMuziekGebied g : GEBIEDEN) {
            if (g.bevat(p) && (beste == null || g.prioriteit() > beste.prioriteit()
                    || g.prioriteit() == beste.prioriteit() && g.oppervlak() < beste.oppervlak())) {
                beste = g;
            }
        }
        return beste;
    }
}
