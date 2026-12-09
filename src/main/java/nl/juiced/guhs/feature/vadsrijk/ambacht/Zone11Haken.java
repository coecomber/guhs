package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * Zone 11 Het Keizerrijk: its gathering spots (slice leven, BOUWPLAN11 3.3, BESLOTEN B7), as data + registrations through the public API
 * (example: {@link Zone10Haken}). Cap 80: level 60-80, the materials of T6 and T7 (no T8, no boss core of its own: the bosses give the
 * Raderkern), zone number 11 ({@code AmbachtPlekken.plek(11, id)} = {@link #plek}). The anchors are the land slices' ({@code PL/land1.json},
 * {@code land2.json}, {@code land4.json}, {@code land.json}).
 * <ul>
 *   <li><b>Plukken:</b> the grey carrots on the fields of Holle Hoeve (lv 62), the fluff by De Pluismolen (lv 70).
 *   <b>Houthakken:</b> the pale trees by Zuchtdorp (bleekhout, lv 64).</li>
 *   <li><b>Mijnen:</b> old paving and scrap by the sheds of the Pompgordel (three heaps, lv 66), grey crystal at the foot of De Grauwe Kammen
 *   (the rim only, lv 74), the loose old treads of De Hongertrappen (three spots, lv 78).</li>
 *   <li><b>Vissen:</b> De Uitmond, round the smugglers' pier (zone 10's water; the pier circle itself is a rest area, lv 64), the ditch of
 *   Grauwbroek (lv 72). The full Schaal (lv 80, after the player's finale, ornamental fish only) is not a gathering group: Z11LevenRegistry.</li>
 *   <li><b>Imkeren:</b> the hives in the orchard of Kruimelkuil, only after hq04 ({@link #voor}, lv 68).</li>
 * </ul>
 * Rules ({@link #mag}, {@link PlekWereld#REGELS}): never in a town, a rest area, a boss arena or the empty land (walls, Kammen, Schaal), nor
 * within {@link #MARGE} of a village; never on a walking route (path, slab, stairs, gravel) or on or beside a Vadsleiding / rail
 * ({@link #route}); never more than {@link #HOOGTE} above or below the anchor. Teachers: {@code zone11_leermeester_koken|smeden}.
 */
public final class Zone11Haken {
    public static final int ZONE = 11;
    /** No spot this close (blocks) to a village (the town ring of the villages). */
    static final int MARGE = 6;
    /** A spot lies at most this much higher or lower than its anchor (the flat lands; the treads of land IV are steps of 2). */
    static final int HOOGTE = 5;
    /** The hives in the orchard of Kruimelkuil come after the village feast (hq04). */
    public static final String KORF_NA = "zone11_hq04_deelfeest";

    /** One gathering group: id, spot kind, spot ({@link #plek}), tier, spots, radius, own level. */
    public record Plek(String id, NodeSoort soort, String poi, int tier, int aantal, int straal, int level) {
    }

    public static final List<Plek> PLEKKEN = List.of(
            new Plek("zone11_pluk_wortels", NodeSoort.KRUID, "zone11_pluk_wortels", 6, 5, 18, 62),
            new Plek("zone11_pluk_pluis", NodeSoort.KRUID, "zone11_amb_pluis", 7, 4, 14, 70),
            new Plek("zone11_hout_bleek", NodeSoort.HOUT, "zone11_hout_bleek", 6, 3, 28, 64),
            new Plek("zone11_mijn_schroot_1", NodeSoort.ERTS, "zone11_amb_schroot_1", 6, 3, 12, 66),
            new Plek("zone11_mijn_schroot_2", NodeSoort.ERTS, "zone11_amb_schroot_2", 6, 3, 12, 66),
            new Plek("zone11_mijn_schroot_3", NodeSoort.ERTS, "zone11_amb_schroot_3", 6, 3, 12, 66),
            new Plek("zone11_mijn_kammen", NodeSoort.ERTS, "zone11_mijn_kammen", 7, 4, 20, 74),
            new Plek("zone11_mijn_treden_1", NodeSoort.ERTS, "zone11_ambacht4_1", 7, 2, 10, 78),
            new Plek("zone11_mijn_treden_2", NodeSoort.ERTS, "zone11_ambacht4_2", 7, 2, 10, 78),
            new Plek("zone11_mijn_treden_3", NodeSoort.ERTS, "zone11_ambacht4_3", 7, 2, 10, 78),
            new Plek("zone11_vis_uitmond", NodeSoort.VIS, "zone11_uitmond", 6, 5, 40, 64),
            new Plek("zone11_vis_sloot", NodeSoort.VIS, "zone11_vis_sloot", 7, 4, 20, 72));

    /** The orchard of Kruimelkuil: group id -> {spot, honey (an existing T7 kind), own level}. */
    public static final Map<String, String[]> KORVEN = Map.of("zone11_korf_boomgaard", new String[] {"zone11_imkerplek", "molenhoning", "68"});

    private static boolean klaar;

    private Zone11Haken() {
    }

    /** A spot of zone 11 (the world's: Z11WereldPlekken, the land slices' json). */
    @Nullable
    public static BlockPos plek(String id) {
        return Z11WereldPlekken.plek(id);
    }

    /**
     * May a spot be at x/y/z: inside zone 11's wild land (or De Uitmond's water, which lies on zone 10's side), not in a town, rest area, boss
     * arena or the empty land, and not within {@link #MARGE} of a village or camp?
     */
    public static boolean mag(double x, double y, double z) {
        Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(x, y, z);
        if (g == null || g.soort() != Z11WereldPlekken.Soort.WILD && !(g.id().equals("zone11_keizerrijk") || g.id().equals("zone11_kammen"))) {
            return g == null && uitmond(x, z);
        }
        for (int[] d : new int[][] {{MARGE, 0}, {-MARGE, 0}, {0, MARGE}, {0, -MARGE}}) {
            Z11WereldPlekken.Gebied n = Z11WereldPlekken.gebied(x + d[0], y, z + d[1]);
            if (n != null && (n.stad() || n.soort() == Z11WereldPlekken.Soort.RUST || n.soort() == Z11WereldPlekken.Soort.BAAS)) {
                return false;
            }
        }
        return !g.id().equals("zone11_kammen") || rand(x, z);
    }

    /** The water round De Uitmond's pier: outside its rest circle, within 48 of the anchor (zone 10's side has no zone-11 area there). */
    static boolean uitmond(double x, double z) {
        BlockPos u = plek("zone11_uitmond");
        return u != null && Math.hypot(x - u.getX(), z - u.getZ()) <= 48;
    }

    /** De Grauwe Kammen: only the rim (an open neighbour cell outside the Kammen within 6 blocks: no climbing). */
    static boolean rand(double x, double z) {
        for (int[] d : new int[][] {{6, 0}, {-6, 0}, {0, 6}, {0, -6}}) {
            if (!Z11WereldPlekken.inKammen(x + d[0], z + d[1])) {
                return true;
            }
        }
        return false;
    }

    /** A walking route, a Vadsleiding or a rail on or right beside the cell (the floor and the cell itself). */
    public static boolean route(Level l, BlockPos p) {
        BlockState onder = l.getBlockState(p.below());
        if (onder.is(Blocks.DIRT_PATH) || onder.is(Blocks.GRAVEL) || onder.getBlock() instanceof SlabBlock || onder.getBlock() instanceof StairBlock
                || onder.is(BlockTags.RAILS) || onder.is(Blocks.COBBLESTONE) || onder.is(Blocks.STONE_BRICKS)) {
            return true;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockState s = l.getBlockState(p.offset(dx, dy, dz));
                    if (s.is(BlockTags.RAILS) || leiding(s)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** The Vadsleiding tint block of kleur (by id: no call into that slice). */
    static boolean leiding(BlockState s) {
        var k = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock());
        return k != null && k.getPath().equals("vr_zone11_leiding");
    }

    /**
     * May this player see and use this group now (Verzamelen asks, VERZOEK line): the orchard's hives only after hq04; everything else always.
     */
    public static boolean voor(ServerPlayer p, AmbachtPlekken.Groep g) {
        return g.zone() != ZONE || !KORVEN.containsKey(g.id()) || Questlog.klaar(p, KORF_NA);
    }

    private static void regel(Plek g) {
        PlekWereld.REGELS.put(g.id(), (l, p, naast) -> {
            BlockPos a = plek(g.poi());
            if (a == null || Math.abs(naast.getY()) > HOOGTE) {
                return false;
            }
            BlockPos echt = a.offset(naast);   // (the real map's position, also when the group is scanned on copied tiles)
            return mag(echt.getX() + 0.5, echt.getY() + 0.5, echt.getZ() + 0.5) && (g.soort() == NodeSoort.VIS || !route(l, p));
        });
    }

    /** The craft screens do not show zone 11 while the server keeps it closed. */
    static boolean verborgen(int zone) {
        return zone == ZONE && ZonePoort.open() < ZONE;
    }

    /** Once, at registration (AmbachtVerhaal). */
    static synchronized void registreer() {
        if (klaar) {
            return;
        }
        klaar = true;
        for (Plek p : PLEKKEN) {
            AmbachtPlekken.groep(p.id(), ZONE, p.poi(), p.soort(), p.tier(), p.aantal(), p.straal(), p.soort().zoek, AmbachtPlekken.LEEG_MIN, AmbachtPlekken.LEEG_MAX);
            AmbachtPlekken.zetLevel(p.id(), p.level());
            regel(p);
        }
        KORVEN.forEach((id, v) -> {
            AmbachtPlekken.korfGroep(id, ZONE, v[0], 7, v[1], 3, 20);
            AmbachtPlekken.zetLevel(id, Integer.parseInt(v[2]));
            PlekWereld.REGELS.put(id, (l, p, naast) -> {
                BlockPos a = plek(v[0]);
                BlockPos echt = a == null ? null : a.offset(naast);
                return echt != null && Math.abs(naast.getY()) <= 6 && !route(l, p) && !Z11WereldPlekken.inKammen(echt.getX(), echt.getZ());
            });
        });
    }
}
