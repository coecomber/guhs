package nl.juiced.guhs.feature.vadsrijk.indeling;

import java.util.ArrayList;
import java.util.List;

/**
 * Ronde 19 "De Grauwe nevel": the dense grey mist wall of the Keizer round the playable part of Het Grote Vasteland. Only the
 * open zones, the land between them and a small margin are free; the rest of the mainland lies behind the nevel (vaguely
 * visible, see the client's {@code GrauweNevelClient}) and {@link Barrieres} pushes everybody back with a line of text.
 * <p><b>Moving it</b> (a new zone opens): add the zone's area to {@link #SPEELBAAR} (its {@link Barrieres#VRIJ} entry via
 * {@link #zone}, a polygon via {@link #veelhoek}, or a road corridor via {@link #weg}). Nothing else: the push-back, the
 * message, the mist wall, the fog and the tests all read this one list.
 * <p>The nevel only trims the mainland's free area ({@link VastelandVorm#vrij}): the zone areas of {@link Barrieres#VRIJ} stay
 * free whatever this list says (live zone 6 never changes) and the open sea keeps its own barrier.
 * <p>Also here: <b>Het Piep Paradijs</b> (the basin inside the mountain ring) is OPEN since 1.12 ({@link #PARADIJS_OPEN}): whoever
 * finds the hidden west tunnel may walk in, no level and no quest needed. The closed state stays ({@link #paradijsOpen} = false,
 * {@code /guhs vadsrijk indeling paradijs dicht}, tests): {@link #DIEPTE} blocks past the ring's outer cliff the friendly push-back
 * starts, so the entrances themselves stay visitable. The other two entrances (south tunnel, north-east pass) lie in the nevel: from
 * the inside they end halfway.
 * <p>Exempt (as every barrier): creative/spectator, scenes, airship passengers ({@link Barrieres#vrijgesteld}); here also ops
 * ({@link #opsVrij}, like the zone gate).
 */
public final class GrauweNevel {
    private GrauweNevel() {
    }

    /** The margin (blocks) round a zone's free area before the nevel starts. */
    public static final double MARGE = 48;
    /** THE switch: Het Piep Paradijs open for survival players? (Piep-leven: open. false = closed again, nothing else.) */
    public static final boolean PARADIJS_OPEN = true;
    /** How far past the ring's outer cliff edge (blocks) the closed paradise starts pushing back. */
    public static final double DIEPTE = 20;

    /** Dev switch ({@code /guhs vadsrijk indeling nevel aan|uit}). */
    public static volatile boolean aan = true;
    /**
     * z8-contract: the highest open zone (the server's {@code openZones}; a SERVER config, so clients know it too). Parts of
     * {@link #SPEELBAAR} that belong to a later zone ({@link #vanaf}) only exist once that zone is open. ZonePoortRegistry sets it.
     */
    public static volatile java.util.function.IntSupplier OPEN = () -> 7;
    /** Live state of the paradise ({@code /guhs vadsrijk indeling paradijs open|dicht}); starts at {@link #PARADIJS_OPEN}. */
    public static volatile boolean paradijsOpen = PARADIJS_OPEN;
    /** Ops (permission 2) walk through the nevel and into the closed paradise ({@code /guhs vadsrijk indeling nevel streng}: off). */
    public static volatile boolean opsVrij = true;

    // ------------------------------------------------------------------------------------------------ the playable areas
    /** A playable area: {@link #diepte} > 0 inside (blocks to its edge, roughly), < 0 outside. */
    public interface Gebied {
        String id();

        double diepte(double x, double z);
    }

    /** A superellipse (p 4, like {@link Barrieres.Vrij}). */
    public record Ellips(String id, double cx, double cz, double rx, double rz) implements Gebied {
        @Override
        public double diepte(double x, double z) {
            double a = Math.abs(x - cx) / rx, b = Math.abs(z - cz) / rz;
            return (1 - Math.pow(a * a * a * a + b * b * b * b, 0.25)) * Math.min(rx, rz);
        }
    }

    /** A polygon (world x/z corners). */
    public record Veelhoek(String id, int[] xs, int[] zs) implements Gebied {
        @Override
        public double diepte(double x, double z) {
            boolean in = false;
            double best = Double.MAX_VALUE;
            for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
                if ((zs[i] > z) != (zs[j] > z) && x < (double) (xs[j] - xs[i]) * (z - zs[i]) / (zs[j] - zs[i]) + xs[i]) {
                    in = !in;
                }
                best = Math.min(best, segAfstand(x, z, xs[j], zs[j], xs[i], zs[i]));
            }
            return in ? best : -best;
        }
    }

    /** A corridor along a polyline (a road running on into the nevel, a tunnel). */
    public record Weg(String id, int[] xs, int[] zs, double half) implements Gebied {
        @Override
        public double diepte(double x, double z) {
            double best = Double.MAX_VALUE;
            for (int i = 0; i + 1 < xs.length; i++) {
                best = Math.min(best, segAfstand(x, z, xs[i], zs[i], xs[i + 1], zs[i + 1]));
            }
            return half - best;
        }
    }

    /** A box (inclusive world blocks), e.g. a zone's tile box plus a margin: every bit of the zone's own map stays free. */
    public record Vak(String id, double minX, double minZ, double maxX, double maxZ) implements Gebied {
        @Override
        public double diepte(double x, double z) {
            double dx = Math.max(minX - x, x - maxX), dz = Math.max(minZ - z, z - maxZ);
            return dx <= 0 && dz <= 0 ? -Math.max(dx, dz) : -Math.hypot(Math.max(dx, 0), Math.max(dz, 0));
        }
    }

    /**
     * Het Piep Paradijs: the basin up to halfway into the ring (the ring's cliffs are the wall there, not the mist). Part of
     * the playable world only while it is open ({@link #paradijsOpen}): else whoever is pushed out goes back west.
     */
    public record Kom(String id) implements Gebied {
        @Override
        public double diepte(double x, double z) {
            return paradijsOpen ? open(x, z) : -Double.MAX_VALUE;
        }

        /** The depth as if the paradise were open (the client's mist: the ring itself is the wall, the basin never gets grey fog). */
        public double open(double x, double z) {
            double dx = x - VastelandVorm.RING_X, dz = (z - VastelandVorm.RING_Z) / VastelandVorm.RING_SQ;
            return (VastelandVorm.RING_RI + VastelandVorm.RING_RO) / 2 - Math.hypot(dx, dz);
        }
    }

    static double segAfstand(double x, double z, double ax, double az, double bx, double bz) {
        double vx = bx - ax, vz = bz - az, l2 = vx * vx + vz * vz;
        double t = l2 <= 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * vx + (z - az) * vz) / l2));
        double px = ax + t * vx - x, pz = az + t * vz - z;
        return Math.sqrt(px * px + pz * pz);
    }

    /** A zone's tile box ({@link VadsrijkZones.Zone}) grown by {@code marge}. */
    public static Gebied vak(VadsrijkZones.Zone z, double marge) {
        return new Vak(z.id + "_vak", z.minX - marge, z.minZ - marge, z.maxX + marge, z.maxZ + marge);
    }

    /** A zone's free area from {@link Barrieres#VRIJ}, grown by {@link #MARGE}. */
    public static Gebied zone(String id) {
        for (Barrieres.Vrij v : Barrieres.VRIJ) {
            if (v.zone().equals(id)) {
                return new Ellips(id, v.cx(), v.cz(), v.rx() + MARGE, v.rz() + MARGE);
            }
        }
        throw new IllegalArgumentException("no free area " + id);
    }

    public static Gebied veelhoek(String id, int... xz) {
        int[] xs = new int[xz.length / 2], zs = new int[xz.length / 2];
        for (int i = 0; i < xs.length; i++) {
            xs[i] = xz[2 * i];
            zs[i] = xz[2 * i + 1];
        }
        return new Veelhoek(id, xs, zs);
    }

    public static Gebied weg(String id, double half, int... xz) {
        Veelhoek v = (Veelhoek) veelhoek(id, xz);
        return new Weg(id, v.xs(), v.zs(), half);
    }

    /** A way through the paradise ring ({@link VastelandVorm#GANGEN}), a little wider. */
    private static void gang(List<Gebied> l, String id) {
        for (VastelandVorm.Gang g : VastelandVorm.GANGEN) {
            if (g.id().equals(id)) {
                l.add(new Weg("gang_" + id, g.xs(), g.zs(), g.half() + 4));
            }
        }
    }

    /**
     * The playable part of the mainland (Ronde 19: zone 6 + zone 7 + the no-man's-land between them + a margin). Coordinates:
     * guhs1100-avontuur/VASTELAND_REVAMP.md "Continentschets" (schets3) and tools/vadsrijk/vasteland/plan_vl.py (ZONES, WEGEN).
     */
    public static final List<Gebied> SPEELBAAR;
    static {
        List<Gebied> l = new ArrayList<>();
        l.add(zone("z6"));                                                          // Het Zijdeland
        l.add(vak(VadsrijkZones.Zone.Z6, 24));                                      // (+ every corner of its own map)
        l.add(zone("z7"));                                                          // Vadswatt (the zone gate keeps it shut until openZones 7)
        l.add(vak(VadsrijkZones.Zone.Z7, 24));
        // the Zijdeland's south coast down to the sea (the free area above stops ~100 blocks short of the beach)
        l.add(veelhoek("z6_zuidkust", 3136, -760, 4250, -760, 4330, -600, 4330, -100, 3136, -100));
        // Vadswatt's west coast and north-west corner down to the sea (likewise)
        l.add(veelhoek("z7_westkust", 3136, -1700, 3600, -1700, 3600, -2640, 3136, -2640));
        // Het Niemandsland between zone 6 and 7: De Vadsstroom + the big bridge, the caravan rest, the fisher's jetty, the flower
        // meadow, the lookout tower, the overturned cart; east up to the paradise ring's cliffs (the mountains are the wall there)
        l.add(veelhoek("niemandsland_6_7", 3136, -1000, 3136, -1720, 3520, -1720, 4000, -1720, 4470, -1690, 4560, -1560,
                4560, -1250, 4470, -1150, 4330, -1080, 4330, -800, 3800, -800, 3800, -1000));
        l.add(new Kom("paradijs"));                                                 // PARADIJS_OPEN
        gang(l, "tunnel_w");                                                        // the west tunnel + its brook into the basin
        gang(l, "tunnel_w_beek");
        // the roads to the closed zones run on up to their first campfire (NIEMANDSLAND.md nl_kampvuur_*, travellers rest there)
        // and then fade into the nevel; the old Imperial boundary posts further on stay vaguely visible behind it (plan_vl WEGEN)
        l.add(weg("weg_saffraan_a", 22, 4250, -750, 4296, -742, 4480, -668, 4650, -600));        // towards kieszone A
        l.add(weg("weg_oostweg", 22, 4480, -1880, 4540, -1882, 4640, -1960, 4790, -2060));       // the Oostweg towards kieszone B
        l.add(weg("weg_vadswatt_c", 22, 4482, -2400, 4520, -2510, 4560, -2625, 4600, -2745));    // north-east towards kieszone C
        // z8: Het Ridderrijk (zone 8), all of it only from openZones 8 ({@link #vanaf}); website: an id z8* opens at zone 8 (nevel.py)
        l.add(zone("z8"));
        l.add(vak(VadsrijkZones.Zone.Z8, 24));
        l.add(veelhoek("z8_overgang", 4240, -860, 4570, -860, 4570, -40, 4240, -40));             // the strip from the Zijdeland (x 4288..4543)
        l.add(veelhoek("z8_zuidkust", 4240, -120, 5860, -120, 5860, 230, 4240, 230));              // the bay of De Berenkuil and the beaches, out to sea
        gang(l, "tunnel_z");                                                        // the Paradise's south tunnel comes out in Het Ridderrijk
        // z9: Het Opengeslagen Boek (zone 9), only from openZones 9; it overlaps zone 8's margin, so there is no mist on their border
        l.add(zone("z9"));
        l.add(vak(VadsrijkZones.Zone.Z9, 24));
        // z10: De Holle Berg (zone 10), only from openZones 10; the Oostweg from Vadswatt and the road from the book come to the square in
        // front of the gate mouth (plan_vl WEGEN vadswatt_b, s_b; PROVISIONAL, the land slice may move them). The Keizerzone stays forbidden.
        l.add(zone("z10"));
        l.add(vak(VadsrijkZones.Zone.Z10, 24));
        // z10-land: on the real land: the Oostweg (vadswatt_b) up to the square; the road from the book (s_b) ends at the mountain's south
        // foot (its last stretch and vadswatt_b east of x 5170 lie under the mountain now) and runs west along the foot to the square
        l.add(weg("z10_oostweg", 22, 4640, -1960, 5000, -2200, 5130, -2222, 5168, -2252));
        l.add(weg("z10_boekweg", 22, 5850, -1700, 5650, -1950, 5557, -2130, 5480, -2122, 5400, -2130, 5320, -2155, 5240, -2168, 5180, -2195, 5168, -2252));
        // z11: Het Keizerrijk (zone 11), only from openZones 11: land I is open land for everyone (continent rule); the inner rings are shut
        // by the walls per player (zone11.Z11Barrieres), not by the nevel, so the whole Keizerrijk counts as playable here. De Grauwe Kammen
        // (unclimbable) and the strip north of the mountain (outside zone 11's tiles) stay in the nevel.
        l.add(zone("z11"));
        l.add(vak(VadsrijkZones.Zone.Z11, 0));
        SPEELBAAR = List.copyOf(l);
    }

    // ------------------------------------------------------------------------------------------------ queries
    /** The zone a part of {@link #SPEELBAAR} opens with: "z8..." and "gang_tunnel_z" = 8, the parts of zones 6/7 = 0 (always). */
    public static int vanaf(String id) {
        if (id.equals("gang_tunnel_z")) {
            return 8;
        }
        int n = 0;
        for (int i = 1; id.startsWith("z") && i < id.length() && Character.isDigit(id.charAt(i)); i++) {
            n = n * 10 + id.charAt(i) - '0';
        }
        return n > 7 ? n : 0;
    }

    /** Does this part / free area belong to a zone the server has not opened? */
    public static boolean dicht(String id) {
        int n = vanaf(id);
        return n > 0 && n > OPEN.getAsInt();
    }

    /** How deep inside the playable part x/z is (blocks, roughly; < 0 = in the nevel). */
    public static double diepte(double x, double z) {
        double best = -Double.MAX_VALUE;
        for (Gebied g : SPEELBAAR) {
            if (dicht(g.id())) {
                continue;
            }
            double d = g.diepte(x, z);
            if (d > best) {
                best = d;
                if (d > 64) {
                    return d;
                }
            }
        }
        return best;
    }

    /**
     * {@link #diepte} for the client's mist: the paradise basin counts as playable even while it is closed (user 2026-11-28: no grey
     * fog inside the basin; the ring is the wall there and the server still sends survival players back while it is closed).
     */
    public static double diepteZicht(double x, double z) {
        double best = -Double.MAX_VALUE;
        for (Gebied g : SPEELBAAR) {
            if (dicht(g.id())) {
                continue;
            }
            double d = g instanceof Kom k ? k.open(x, z) : g.diepte(x, z);
            if (d > best) {
                best = d;
                if (d > 64) {
                    return d;
                }
            }
        }
        return best;
    }

    /** In the nevel? (Only on the mainland: the box of {@link VastelandVorm}.) */
    public static boolean inNevel(double x, double z) {
        return aan && VastelandVorm.inGebied(x, z) && diepte(x, z) < 0;
    }

    /** The direction (unit x/z) towards the playable part (the steepest rise of {@link #diepte}). */
    public static double[] terugRichting(double x, double z) {
        double gx = diepte(x + 2, z) - diepte(x - 2, z), gz = diepte(x, z + 2) - diepte(x, z - 2);
        double l = Math.hypot(gx, gz);
        if (l < 1e-6) {
            return new double[] {0, 0};
        }
        return new double[] {gx / l, gz / l};
    }

    /** A spot {@code binnen} blocks inside the playable part, found by walking up {@link #diepte} from x/z. */
    public static double[] terugPunt(double x, double z, double binnen) {
        for (int i = 0; i < 12; i++) {
            double d = diepte(x, z);
            if (d >= binnen) {
                break;
            }
            double[] r = terugRichting(x, z);
            if (r[0] == 0 && r[1] == 0) {
                break;
            }
            double stap = Math.max(4, binnen - d);
            x += r[0] * stap;
            z += r[1] * stap;
        }
        return new double[] {x, z};
    }

    /** Is the paradise closed AND is x/z in it ({@link #DIEPTE} past the ring's outer cliff, at any height)? */
    public static boolean paradijsDicht(double x, double y, double z) {
        return !paradijsOpen && inParadijs(x, z);
    }

    /** Within the ring, {@link #DIEPTE} or more past its (wobbly) outer cliff edge: the basin, the tunnels' insides, the pass. */
    public static boolean inParadijs(double x, double z) {
        if (Math.abs(x - VastelandVorm.RING_X) > VastelandVorm.RING_RO + 30 || Math.abs(z - VastelandVorm.RING_Z) > VastelandVorm.RING_RO + 30) {
            return false;
        }
        double[] r = VastelandVorm.ring(x, z);
        return r[0] < r[2] - DIEPTE;
    }

    /** Where a player who is deep in the closed paradise (no free spot known) is put: just outside the west tunnel. */
    public static double[] paradijsUitgang() {
        for (VastelandVorm.Gang g : VastelandVorm.GANGEN) {
            if (g.id().equals("tunnel_w")) {
                return new double[] {g.xs()[0] + 0.5, g.zs()[0] + 0.5};
            }
        }
        return new double[] {4400.5, -1398.5};
    }
}
