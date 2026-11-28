package nl.juiced.guhs.feature.vadsrijk.zone7.stad;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import nl.juiced.guhs.feature.vadsrijk.contra.ContraSoort;
import nl.juiced.guhs.feature.vadsrijk.contra.VadswattAnkers;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;

/**
 * Z7-STAD: which ward of Vadswatt a spot belongs to (pure math, both sides). The city plan (renders-vadswatt/outlines/stadsplan.png,
 * tools/vadsrijk/zone7/kit/stadlayout.py {@code wijk_van}): angle sectors around De Grote Vadscentrale (with the plan's wiggle),
 * outside the Raderring the four outer wards (NW Ambachtswijk, NE Uitvinderswijk, SE Stationswijk, SW Havenwijk), inside it the
 * two inner quarters (Hoedenkwartier north, Marktkwartier south) and the Centrale plein; outside the wall the platteland, except
 * the south quay and canal (the Raderkade: Havenwijk). The parts of a machine (its frame, its glowing pipes) follow the ward of
 * the machine ({@link #machineWijk}), wherever it stands.
 * <p>Ward light ("half + vol", VASTELAND_REVAMP ronde 14-17): the five ward chains each light their ward HALF; after main step 4 the
 * Centrale wakes up and everything glows FULL, also the inner quarters and the plein.
 */
public final class Z7Wijken {
    /** The five wards with a chain, in the order of the actions {@code z7_licht:<wijk>} and of the Bubbelbatterij towers. */
    public static final List<String> WIJKEN = List.of("ambacht", "haven", "uitvinder", "station", "platteland");
    public static final int AMBACHT = 0, HAVEN = 1, UITVINDER = 2, STATION = 3, PLATTELAND = 4, HOEDEN = 5, MARKT = 6, CENTRALE = 7, BUITEN = -1;
    /** Ward light levels. */
    public static final int UIT = 0, HALF = 1, VOL = 2;

    static final double PLEIN_R = 62, RING0 = 126, RING1 = 136;

    /** The wall (the plan's control points, local: Centrale = 0, 0; +z = south). */
    private static final double[][] MUUR = {
            {188, 229}, {150, 229}, {110, 229}, {70, 229}, {34, 229}, {0, 229}, {-34, 229}, {-70, 229}, {-110, 229}, {-146, 229},
            {-176, 236}, {-204, 222}, {-222, 190}, {-221, 150}, {-221, 110}, {-221, 70}, {-221, 30}, {-221, -10}, {-221, -50}, {-221, -90},
            {-214, -140}, {-194, -180}, {-156, -216}, {-110, -238}, {-56, -251}, {0, -257}, {56, -252}, {112, -240}, {166, -214},
            {205, -178}, {229, -138}, {241, -100}, {249, -50}, {251, 0}, {247, 50}, {237, 100}, {216, 150}};

    private Z7Wijken() {
    }

    public static int index(String wijk) {
        return WIJKEN.indexOf(wijk.toLowerCase(Locale.ROOT));
    }

    /** Is this block inside zone 7's tiles? */
    public static boolean inZone(double x, double z) {
        return x >= Z7WereldPlekken.MIN_X && x < Z7WereldPlekken.MAX_X + 1 && z >= Z7WereldPlekken.MIN_Z && z < Z7WereldPlekken.MAX_Z + 1;
    }

    /** The ward of a world block (x, z): {@link #AMBACHT} .. {@link #CENTRALE}, or {@link #BUITEN} outside zone 7. */
    public static int wijk(double x, double z) {
        if (!inZone(x, z)) {
            return BUITEN;
        }
        int m = machineWijk(x, z);
        if (m != BUITEN) {
            return m;
        }
        return plan(x - Z7WereldPlekken.CENTRALE_X, z - Z7WereldPlekken.CENTRALE_Z);
    }

    /** The city plan only (local coordinates). */
    static int plan(double lx, double lz) {
        double r = Math.hypot(lx, lz);
        double a = (Math.toDegrees(Math.atan2(lz, lx)) + 360) % 360;
        a = a + 7 * Math.sin(r / 21.0 + 1.3) + 4 * Math.sin(r / 9.0);
        double aa = ((a % 360) + 360) % 360;
        if (!binnen(lx, lz)) {
            return lz > 180 && Math.abs(lx) < 320 ? HAVEN : PLATTELAND;
        }
        if (r < PLEIN_R + 2) {
            return CENTRALE;
        }
        double rb = RING0 + 5 * Math.sin(Math.toRadians(a) * 5 + 0.7);
        if (r < rb) {
            return aa > 180 ? HOEDEN : MARKT;
        }
        if (aa >= 270) {
            return UITVINDER;
        } else if (aa < 90) {
            return STATION;
        } else if (aa < 180) {
            return HAVEN;
        }
        return AMBACHT;
    }

    /** Inside the wall (point in polygon). */
    static boolean binnen(double x, double z) {
        boolean in = false;
        for (int i = 0, j = MUUR.length - 1; i < MUUR.length; j = i++) {
            double xi = MUUR[i][0], zi = MUUR[i][1], xj = MUUR[j][0], zj = MUUR[j][1];
            if ((zi > z) != (zj > z) && x < (xj - xi) * (z - zi) / (zj - zi) + xi) {
                in = !in;
            }
        }
        return in;
    }

    /** A machine's ward: the ward its light belongs to (the design's "bron per wijk"), or BUITEN for machines without one. */
    public static int groep(String ankerId) {
        if (ankerId.startsWith("raderkade") || ankerId.equals("vadsschroef") || ankerId.equals("raderlift")) {
            return HAVEN;
        }
        if (ankerId.equals("stormvanger") || ankerId.equals("hemelorrery")) {
            return UITVINDER;
        }
        if (ankerId.startsWith("windvlieger") || ankerId.equals("zonnekroon")) {
            return PLATTELAND;
        }
        if (ankerId.equals("stoomgeisers") || ankerId.equals("stoomcarrousel") || ankerId.equals("guhrad") || ankerId.equals("klokspits")) {
            return CENTRALE;
        }
        return BUITEN;
    }

    /** Within the reach of a machine with a ward (its frame), that ward; else BUITEN. */
    static int machineWijk(double x, double z) {
        for (VadswattAnkers.Anker a : VadswattAnkers.ALLE) {
            int g = groep(a.id());
            if (g == BUITEN) {
                continue;
            }
            ContraSoort s = a.soort();
            int r = Math.min(16, Math.max(Math.max(-s.x0, s.x1), Math.max(-s.z0, s.z1)));
            if (Math.abs(x - a.pos().getX()) <= r && Math.abs(z - a.pos().getZ()) <= r + (s == ContraSoort.VADSSCHROEF ? 8 : 0)) {
                return g;
            }
        }
        return BUITEN;
    }

    /**
     * The light level a block in ward w gets (UIT, HALF, VOL) for a player whose ward levels are {@code licht} (per ward 0..2)
     * and {@code vol} (the Centrale is awake).
     */
    public static int niveau(int w, int[] licht, boolean vol) {
        if (w == BUITEN) {
            return VOL;
        }
        if (vol) {
            return VOL;
        }
        return w <= PLATTELAND ? Math.min(HALF, licht[w]) : UIT;
    }

    /** The light key of a ward index ("ambacht" .. "platteland"), or null for the inner quarters/plein. */
    @Nullable
    public static String naam(int w) {
        return w >= 0 && w < WIJKEN.size() ? WIJKEN.get(w) : null;
    }

    /** The distance (blocks, flat) from the Centrale: the light wave of the awakening travels outwards ring by ring. */
    public static double straal(BlockPos p) {
        return Math.hypot(p.getX() + 0.5 - Z7WereldPlekken.CENTRALE_X, p.getZ() + 0.5 - Z7WereldPlekken.CENTRALE_Z);
    }
}
