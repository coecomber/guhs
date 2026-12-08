package nl.juiced.guhs.feature.vadsrijk.zone11;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.indeling.Barrieres;
import nl.juiced.guhs.feature.vadsrijk.indeling.VadsrijkZones;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Deuren;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.decor.Z10Poort;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;

/**
 * z11-contract: the per-player barriers of Het Keizerrijk, through {@link Barrieres#PER_SPELER} (the same push-back and line as every
 * barrier; BOUWPLAN11 2.6). Rows in {@link Z11Deuren}, in this order (the first one shut for him speaks):
 * <ol>
 * <li>{@code zone11_poort1..4}: the passage of each gate (17 wide), open with {@code zone11_poort<n>} (verhaal sets it at the end of
 * scene {@code ringpoort<n>}: the ring AND the main line before it, VERHAAL11 V2);</li>
 * <li>{@code zone11_achter_muur1..4}: the land BEHIND each wall (closer to the Schaal than the wall's inner face minus its wobble), with the
 * same flag: so nobody gets round a wall at all, not by the coast, not over the Kammen, not by gliding, climbing or swimming;</li>
 * <li>{@code zone11_schaal} (the kom, radius 118) and {@code zone11_balkon} (the throne balcony): only after the own finale
 * ({@link Z11Ids#VLAG_SCHAAL_VOL});</li>
 * <li>{@code zone11_plafond1..3}: an invisible ceiling over walls 1-3 (from their top up), gone for a player with
 * {@link Z11Ids#VLAG_VLEUGELS_VASTELAND} (Vahoegje's wing rule, BOUWPLAN11 6.1);</li>
 * <li>{@code zone11_kust1..4}: the water round each wall end ({@code koppen} of the wall's data), with the wall's flag;</li>
 * <li>{@code zone11_kammen}: De Grauwe Kammen above {@code KAMMEN_VANAF_Y}, for nobody (unclimbable, BOUWPLAN11 2.1);</li>
 * <li>{@code zone11_grenspoort}: the slab of the great doors of De Grenspoort (zone 10 hall 7) without the cat flap, open with
 * {@code zone10_poort_open} (all four rings): through them you walk into land I (the land slice frees the slab in the tiles).</li>
 * </ol>
 * The cat flap ({@code Z10Barrieres}, {@code zone10_luik_open}) and the smuggler boat to De Uitmond stay zone 10's doors; land I itself is
 * open for everyone once the server opens zone 11 ({@code VastelandVorm.verboden} keeps the Keizerrijk shut until then).
 * <p>The numbers come from the walls' DATA (Z11WereldPlekken.MUREN, KAMMEN; PROVISIONAL from the contract, the land slice refines them):
 * the rows read them once, at registration.
 */
public final class Z11Barrieres {
    /** Blocks of slack round a wall band and its gate. */
    static final int MARGE = 3;
    /** Radius of the Schaal's kom (BOUWPLAN11 1.1). */
    public static final int SCHAAL_STRAAL = 118;

    private Z11Barrieres() {
    }

    static boolean inZone11(double x, double z) {
        return VadsrijkZones.zoneVan(x, z) == VadsrijkZones.Zone.Z11;
    }

    private static BlockPos a(String id, BlockPos anders) {
        BlockPos b = Z11WereldPlekken.plek(id);
        return b != null ? b : anders;
    }

    /** The spot just outside the gate of wall m (further from the Schaal), at the gate's floor. */
    public static BlockPos buiten(Z11WereldPlekken.Muur m) {
        BlockPos g = a(m.poort(), new BlockPos(Z11Ids.MIDDEN_X + m.straal(), m.bodem(), Z11Ids.MIDDEN_Z));
        double ux = g.getX() - Z11Ids.MIDDEN_X, uz = g.getZ() - Z11Ids.MIDDEN_Z, l = Math.max(1, Math.hypot(ux, uz)), d = m.dik() / 2.0 + MARGE + 4;
        return BlockPos.containing(g.getX() + ux / l * d, g.getY(), g.getZ() + uz / l * d);
    }

    /** Once (Z11Contract): the contract's rows, then the hook. */
    public static void registreer() {
        if (Z11Deuren.van("zone11_poort1") == null) {
            VadsrijkZones.Zone zo = VadsrijkZones.Zone.Z11;
            BlockPos laag = new BlockPos(zo.minX, -64, zo.minZ), hoog = new BlockPos(zo.maxX, 320, zo.maxZ);
            // 1. the gates
            for (Z11WereldPlekken.Muur m : Z11WereldPlekken.MUREN) {
                BlockPos g = Z11WereldPlekken.plek(m.poort());
                if (g == null) {
                    continue;
                }
                double ux0 = g.getX() + 0.5 - Z11Ids.MIDDEN_X, uz0 = g.getZ() + 0.5 - Z11Ids.MIDDEN_Z, l = Math.max(1, Math.hypot(ux0, uz0));
                double ux = ux0 / l, uz = uz0 / l, tx = -uz, tz = ux, hb = m.breed() / 2.0 + 1, hd = m.dik() / 2.0 + MARGE;
                double gx = g.getX() + 0.5, gz = g.getZ() + 0.5;
                int y0 = g.getY() - 2, y1 = g.getY() + m.hoog() + 2, r = (int) Math.ceil(Math.hypot(hb, hd));
                String vlag = Z11Ids.poortVlag(m.n());
                Z11Deuren.voeg(m.poort(), g.offset(-r, -2, -r), new BlockPos(g.getX() + r, y1, g.getZ() + r), "zone11:ring" + m.n() + " (scene ringpoort" + m.n() + ")",
                        p -> Questlog.vlag(p, vlag), List.of(buiten(m)), (x, y, z) -> {
                            double dx = x - gx, dz = z - gz;
                            return y >= y0 && y <= y1 && Math.abs(dx * tx + dz * tz) <= hb && Math.abs(dx * ux + dz * uz) <= hd;
                        }, "zone11_muur" + m.n());
            }
            // 2. the land behind each wall
            for (Z11WereldPlekken.Muur m : Z11WereldPlekken.MUREN) {
                double binnen = m.straal() - m.dik() / 2.0 - m.wiebel() - 2;
                String vlag = Z11Ids.poortVlag(m.n());
                Z11Deuren.voeg("zone11_achter_muur" + m.n(), laag, hoog, "zone11_poort" + m.n() + " (the gate of wall " + m.n() + ")", p -> Questlog.vlag(p, vlag),
                        List.of(buiten(m)), (x, y, z) -> Z11WereldPlekken.straal(x, z) < binnen && inZone11(x, z), "zone11_muur" + m.n());
            }
            // 3. the Schaal and the throne balcony: after the own finale
            Z11WereldPlekken.Muur m4 = Z11WereldPlekken.muur(4);
            BlockPos poortkamer = a("zone11_poortkamer", m4 != null ? buiten(m4) : new BlockPos(6280, 150, -3529));
            Z11Deuren.voeg("zone11_schaal", laag, hoog, "zone11_schaal_vol (hq17, the own finale)", p -> Questlog.vlag(p, Z11Ids.VLAG_SCHAAL_VOL),
                    List.of(poortkamer), (x, y, z) -> Z11WereldPlekken.straal(x, z) < SCHAAL_STRAAL && inZone11(x, z), "zone11_schaal");
            BlockPos b = Z11WereldPlekken.plek("zone11_troonbalkon");
            if (b != null) {
                Z11Deuren.voeg("zone11_balkon", b.offset(-14, -8, -14), b.offset(14, 16, 14), "zone11_schaal_vol (hq17, the own finale)",
                        p -> Questlog.vlag(p, Z11Ids.VLAG_SCHAAL_VOL), List.of(poortkamer), null, "zone11_balkon");
            }
            // 4. the ceilings over walls 1-3 (Muur 4 is the Burcht: its inside is closed anyway)
            for (Z11WereldPlekken.Muur m : Z11WereldPlekken.MUREN) {
                if (m.n() > 3) {
                    continue;
                }
                double band = m.dik() / 2.0 + m.wiebel() + MARGE;
                int top = m.top();
                Z11Deuren.voeg("zone11_plafond" + m.n(), laag, hoog, "vleugels_vasteland (Vahoegje's wings over the whole mainland)",
                        p -> Questlog.vlag(p, Z11Ids.VLAG_VLEUGELS_VASTELAND), List.of(buiten(m)),
                        (x, y, z) -> y >= top && Math.abs(Z11WereldPlekken.straal(x, z) - m.straal()) <= band && inZone11(x, z), "zone11_plafond");
            }
            // 5. the water round the wall ends
            for (Z11WereldPlekken.Muur m : Z11WereldPlekken.MUREN) {
                if (m.koppen().isEmpty()) {
                    continue;
                }
                double band = m.dik() / 2.0 + m.wiebel() + MARGE;
                List<int[]> koppen = m.koppen();
                String vlag = Z11Ids.poortVlag(m.n());
                Z11Deuren.voeg("zone11_kust" + m.n(), laag, hoog, "zone11_poort" + m.n() + " (the gate of wall " + m.n() + ")", p -> Questlog.vlag(p, vlag),
                        List.of(buiten(m)), (x, y, z) -> {
                            if (Math.abs(Z11WereldPlekken.straal(x, z) - m.straal()) > band) {
                                return false;
                            }
                            for (int[] k : koppen) {
                                if (Math.hypot(x - k[0], z - k[1]) <= KOP) {
                                    return true;
                                }
                            }
                            return false;
                        }, "zone11_muur" + m.n());
            }
            // 6. De Grauwe Kammen: nobody climbs them
            if (Z11WereldPlekken.KAMMEN_X.length >= 3) {
                int vanaf = Z11WereldPlekken.KAMMEN_VANAF_Y;
                Z11Deuren.voeg("zone11_kammen", new BlockPos(zo.minX, vanaf, zo.minZ), new BlockPos(zo.maxX, 320, zo.maxZ), "nothing (unclimbable)",
                        p -> false, List.of(a("zone11_holle_hoeve", Z11WereldPlekken.AANKOMST)),
                        (x, y, z) -> Z11WereldPlekken.inKammen(x, z) && inZone11(x, z), "zone11_kammen");
            }
            // 7. the great doors of De Grenspoort (zone 10 hall 7): their slab, without the cat flap
            double[] hal = Z10Poort.w(Z10Poort.DA1 + 6, 0);
            BlockPos binnenkant = BlockPos.containing(hal[0], Z10Poort.Y0, hal[1]);
            Z11Deuren.voeg("zone11_grenspoort", new BlockPos((int) Z10Poort.X0 - 32, Z10Poort.Y0 - 1, (int) Z10Poort.Z0 - 32),
                    new BlockPos((int) Z10Poort.X0 + 32, Z10Poort.Y1, (int) Z10Poort.Z0 + 32), "zone10_poort_open (all four rings, zone 10 hq08)",
                    p -> Questlog.vlag(p, Z10Ids.VLAG_POORT), List.of(binnenkant), (x, y, z) -> {
                        double[] ab = Z10Poort.l(x, z);
                        if (ab[0] < Z10Poort.DA0 - 0.5 || ab[0] > Z10Poort.DA1 + 0.5 || Math.abs(ab[1]) > Z10Poort.HALF) {
                            return false;
                        }
                        Z10Deuren.Deur luik = Z10Deuren.van("zone10_kattenluik");
                        return luik == null || !luik.bevat(x, y, z);
                    }, "zone10_poort");
        }
        if (!Barrieres.PER_SPELER.contains(HAAK)) {
            Barrieres.PER_SPELER.add(HAAK);
        }
    }

    /** How far (blocks) round a wall end the water is closed. */
    static final double KOP = 40;

    static final Barrieres.PerSpeler HAAK = (p, x, y, z) -> {
        Z11Deuren.Deur d = Z11Deuren.dichtVoor(p, x, y, z);
        if (d == null) {
            return null;
        }
        Vec3 best = null;
        for (BlockPos b : d.uit()) {
            Vec3 v = Vec3.atBottomCenterOf(b);
            if (best == null || v.distanceToSqr(x, y, z) < best.distanceToSqr(x, y, z)) {
                best = v;
            }
        }
        return new Barrieres.Dicht(d.tekst(), best);
    };
}
