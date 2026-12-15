package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.guhscape.actie.GsActie;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.gevecht.GsAanvalType;
import nl.juiced.guhs.feature.guhscape.gevecht.GsBoosts;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;

/**
 * Behendigheid (first tier): the <b>Hooibalenbaan</b> east of Knabbelstede (SKILLPLEKKEN: hooibalen, hekjes, molenbalk; plus a rope
 * over the second ditch and the barn roof), 70 base XP a lap (SKILLS 17).
 * <ul>
 *   <li>An obstacle is a STERK script (MECHANIEK 1.4/2.6): walk onto its start tile, then the guh moves over it in a fixed number of
 *   game ticks along fixed key points (several per tick, so the climb, the swing and the jumps look smooth on the client) and ends on
 *   the end tile. Clicks are ignored meanwhile ({@link DorpBezig}).</li>
 *   <li>Some obstacles can fail (MECHANIEK 4.1 roll at the start): the guh falls (into the ditch, over a hurdle), takes 1-3 damage
 *   and lands on a fixed tile.</li>
 *   <li>Doing all obstacles in order gives the lap bonus at the last one, and now and then a golden feather appears on the course
 *   (Dakloper Wipwap's shop takes them later).</li>
 * </ul>
 * Course coordinates are relative to {@link DorpPlekken#baan}: x along the course, y = feet level 0, z across.
 */
public final class Behendigheid {
    public static final double RONDE_XP = 18;
    /** Sub-points per game tick sent to the client (smooth climbing). */
    static final int PUNTEN_PER_TICK = 3;

    /** One obstacle. Frames: {t, dx, dy, dz} relative to the start tile's feet middle; the last t = the number of ticks. */
    public static final class Obstakel {
        public final String id, werkwoord;
        public final int nr, level, laag, hoog, schadeMin, schadeMax;
        public final double xp;
        /** Box (x0,y0,z0,x1,y1,z1), start tile, end tile (dx,dy,dz), fail landing tile. */
        public final int[] doos, start, eind, faalEind;
        final double[][] frames, faalFrames;

        Obstakel(String id, int nr, String werkwoord, int level, double xp, int laag, int hoog, int schadeMin, int schadeMax, int[] doos, int[] start,
                int[] eind, double[][] frames, int[] faalEind, double[][] faalFrames) {
            this.id = id;
            this.nr = nr;
            this.werkwoord = werkwoord;
            this.level = level;
            this.xp = xp;
            this.laag = laag;
            this.hoog = hoog;
            this.schadeMin = schadeMin;
            this.schadeMax = schadeMax;
            this.doos = doos;
            this.start = start;
            this.eind = eind;
            this.frames = frames;
            this.faalEind = faalEind;
            this.faalFrames = faalFrames;
        }

        public int ticks() {
            return (int) Math.ceil(frames[frames.length - 1][0]);
        }

        public boolean kanFalen() {
            return hoog > 0;
        }

        /** The menu verb ("Klauteren-over"), lang gui.guhs.guhscape.dorp.actie.&lt;werkwoord&gt;. */
        public String werkwoordSleutel() {
            return "gui.guhs.guhscape.dorp.actie." + werkwoord;
        }

        public String naamSleutel() {
            return "gui.guhs.guhscape.dorp.plek." + id;
        }
    }

    private static int[] p(int... v) {
        return v;
    }

    private static double[] f(double... v) {
        return v;
    }

    /** The Hooibalenbaan, in order. (Geometry: DorpBouw.baan builds exactly this.) */
    public static final List<Obstakel> OBSTAKELS = List.of(
            new Obstakel("hooibalen", 0, "klauteren_over", 1, 7, 0, 0, 0, 0, p(4, 0, -3, 4, 1, 3), p(2, 0, 0), p(6, 0, 0),
                    new double[][] {f(0, 0, 0, 0), f(1, 1.1, 0.4, 0), f(2, 1.7, 1.6, 0), f(3, 2.3, 2.05, 0), f(4, 3.2, 1.0, 0), f(5, 4, 0, 0)}, null, null),
            new Obstakel("hekjes", 1, "springen_over", 1, 8, 210, 300, 1, 2, p(10, 0, -1, 14, 0, 1), p(8, 0, 0), p(16, 0, 0),
                    new double[][] {f(0, 0, 0, 0), f(1, 1.2, 0, 0), f(1.5, 2, 1.3, 0), f(2, 2.8, 0, 0), f(2.5, 3.4, 0, 0), f(3, 4, 1.3, 0),
                            f(3.5, 4.7, 0, 0), f(4, 5.2, 0, 0), f(4.5, 6, 1.3, 0), f(5, 6.8, 0, 0), f(6, 8, 0, 0)},
                    p(11, 0, 0), new double[][] {f(0, 0, 0, 0), f(1, 1.2, 0, 0), f(1.5, 2, 1.3, 0), f(2, 2.8, 0, 0), f(2.5, 3.3, 0, 0),
                            f(3, 3.7, 0.6, 0), f(3.5, 3.4, 0.15, 0), f(4, 3, 0, 0)}),
            new Obstakel("molenbalk", 2, "balanceren_over", 1, 10, 170, 300, 1, 3, p(18, -1, 0, 26, 1, 0), p(17, 0, 0), p(27, 0, 0),
                    new double[][] {f(0, 0, 0, 0), f(1, 1.1, 0, 0.08), f(2, 2.2, 0, -0.1), f(3, 3.3, 0, 0.1), f(4, 4.4, 0, -0.08), f(5, 5.5, 0, 0.1),
                            f(6, 6.6, 0, -0.1), f(7, 7.7, 0, 0.08), f(8, 8.8, 0, 0), f(9, 10, 0, 0)},
                    p(22, 0, 5), new double[][] {f(0, 0, 0, 0), f(1, 1.1, 0, 0.08), f(2, 2.2, 0, -0.1), f(3, 3.3, 0, 0.18), f(3.5, 3.8, -0.2, 0.5),
                            f(4, 4.0, -1.5, 1.0), f(5, 4.2, -1.4, 2.4), f(6, 4.4, -1.3, 3.8), f(6.5, 4.6, -0.4, 4.6), f(7, 5, 0, 5)}),
            new Obstakel("touw", 3, "slingeren_aan", 1, 9, 180, 300, 1, 3, p(32, -2, -3, 32, 4, 3), p(29, 0, 0), p(35, 0, 0),
                    new double[][] {f(0, 0, 0, 0), f(0.5, 0.8, 0.5, 0), f(1, 1.6, 0.6, 0), f(1.5, 2.6, 0.2, 0), f(2, 3.5, 0.6, 0), f(2.5, 4.4, 1.0, 0),
                            f(3, 5.3, 0.4, 0), f(4, 6, 0, 0)},
                    p(29, 0, 0), new double[][] {f(0, 0, 0, 0), f(0.5, 0.8, 0.5, 0), f(1, 1.6, 0.6, 0), f(1.5, 2.6, 0.2, 0), f(2, 3.0, -1.5, 0),
                            f(3, 2.0, -1.4, 0), f(4, 1.0, -0.8, 0), f(4.5, 0.4, -0.2, 0), f(5, 0, 0, 0)}),
            new Obstakel("ladder", 4, "klimmen_op", 1, 6, 0, 0, 0, 0, p(37, 0, 0, 37, 2, 0), p(37, 0, 0), p(38, 4, 0),
                    new double[][] {f(0, 0, 0, 0), f(1, 0.1, 1.1, 0), f(2, 0.15, 2.3, 0), f(3, 0.2, 3.5, 0), f(4, 1, 4, 0)}, null, null),
            new Obstakel("schoorsteen", 5, "klauteren_langs", 1, 6, 0, 0, 0, 0, p(40, 4, 0, 40, 5, 0), p(39, 4, 0), p(41, 4, 0),
                    new double[][] {f(0, 0, 0, 0), f(1, 0.6, 0, 0.8), f(2, 1.4, 0, 0.8), f(3, 2, 0, 0)}, null, null),
            new Obstakel("hooiberg", 6, "springen_in", 1, 6, 0, 0, 0, 0, p(44, 0, -1, 46, 1, 1), p(43, 4, 0), p(47, 0, 0),
                    new double[][] {f(0, 0, 0, 0), f(0.7, 1.2, 0.8, 0), f(1.5, 2.3, -1.5, 0), f(2, 2.6, -3.0, 0), f(2.5, 3.3, -3.4, 0), f(3, 4, -4, 0)},
                    null, null));

    /**
     * The Guhschool's mini course (golf 3 tutorial, place GS; anchor = its start tile, the course runs WEST): the balance beam, the
     * stepping stones over the ditch, the slab zigzag, the finish flag. Never fails (a school course).
     */
    public static final List<Obstakel> MINI = List.of(
            new Obstakel("gs_balk", 0, "balanceren_over", 1, 5, 0, 0, 0, 0, p(-7, 0, 0, -1, 1, 0), p(0, 0, 0), p(-9, 0, 0),
                    new double[][] {f(0, 0, 0, 0), f(1, -1, 0.5, 0), f(2, -2, 1, 0.06), f(3, -3.2, 1, -0.08), f(4, -4.4, 1, 0.08), f(5, -5.6, 1, -0.06),
                            f(6, -6.8, 1, 0.05), f(7, -8, 0.5, 0), f(8, -9, 0, 0)}, null, null),
            new Obstakel("gs_stenen", 1, "springen_over", 1, 5, 0, 0, 0, 0, p(-15, -1, -1, -12, 0, -1), p(-11, 0, -1), p(-16, 0, -1),
                    new double[][] {f(0, 0, 0, 0), f(0.5, -0.6, 0.5, 0), f(1, -1.2, 0, 0), f(1.5, -1.9, 0.5, 0), f(2, -2.5, 0, 0), f(2.5, -3.2, 0.5, 0),
                            f(3, -3.9, 0, 0), f(3.5, -4.5, 0.4, 0), f(4, -5, 0, 0)}, null, null),
            new Obstakel("gs_zigzag", 2, "klauteren_over", 1, 5, 0, 0, 0, 0, p(-19, 0, -5, -17, 0, -1), p(-16, 0, -1), p(-20, 0, -7),
                    new double[][] {f(0, 0, 0, 0), f(1, -1, 0.5, 0), f(2, -2, 0.5, -1), f(3, -2, 0.5, -2), f(4, -3, 0.5, -3), f(5, -3, 0.5, -4),
                            f(6, -4, 0.5, -5), f(7, -4, 0, -6)}, null, null),
            new Obstakel("gs_vlag", 3, "aantikken", 1, 5, 0, 0, 0, 0, p(-21, 0, -8, -21, 3, -7), p(-20, 0, -7), p(-20, 0, -7),
                    new double[][] {f(0, 0, 0, 0), f(1, -0.35, 0.4, -0.2), f(2, 0, 0, 0)}, null, null));

    /** The course of a place: the Hooibalenbaan, or on the Guhschool island the mini course. */
    public static List<Obstakel> baan(DorpPlekken.Plaats p) {
        return p == DorpPlekken.Plaats.GS ? MINI : OBSTAKELS;
    }

    /** Per player: the index of the next obstacle of a clean lap (transient, like the old game: a relog starts a new lap). */
    private static final Map<UUID, Integer> VOLGENDE = new HashMap<>();

    private Behendigheid() {
    }

    @Nullable
    public static Obstakel van(String id) {
        for (Obstakel o : OBSTAKELS) {
            if (o.id.equals(id)) {
                return o;
            }
        }
        for (Obstakel o : MINI) {
            if (o.id.equals(id)) {
                return o;
            }
        }
        return null;
    }

    static int lv(ServerPlayer p) {
        return GsBoosts.effectief(p, GsSkill.BEHENDIGHEID);
    }

    /** The smooth points of ticks (from, to] of these frames, absolute (start feet middle + offset). */
    static List<Vec3> punten(double[][] frames, Vec3 basis, int tickNr) {
        List<Vec3> l = new ArrayList<>();
        for (int k = 1; k <= PUNTEN_PER_TICK; k++) {
            double t = tickNr - 1 + k / (double) PUNTEN_PER_TICK;
            l.add(basis.add(op(frames, t)));
        }
        return l;
    }

    /** The point of the frames at time t (linear between key points). */
    static Vec3 op(double[][] frames, double t) {
        if (t <= frames[0][0]) {
            return new Vec3(frames[0][1], frames[0][2], frames[0][3]);
        }
        for (int i = 1; i < frames.length; i++) {
            if (t <= frames[i][0]) {
                double[] a = frames[i - 1], b = frames[i];
                double u = (t - a[0]) / Math.max(1e-6, b[0] - a[0]);
                return new Vec3(a[1] + (b[1] - a[1]) * u, a[2] + (b[2] - a[2]) * u, a[3] + (b[3] - a[3]) * u);
            }
        }
        double[] z = frames[frames.length - 1];
        return new Vec3(z[1], z[2], z[3]);
    }

    /** The lap bookkeeping after a successful obstacle; true = the lap is complete (bonus given). */
    static boolean gedaan(ServerPlayer p, Obstakel o) {
        int v = VOLGENDE.getOrDefault(p.getUUID(), 0);
        int nieuw = o.nr == v ? v + 1 : o.nr == 0 ? 1 : -1;
        List<Obstakel> lijst = MINI.contains(o) ? MINI : OBSTAKELS;
        if (o.nr == lijst.size() - 1 && v == o.nr) {
            VOLGENDE.put(p.getUUID(), 0);
            return true;
        }
        VOLGENDE.put(p.getUUID(), nieuw < 0 ? 0 : nieuw);
        return false;
    }

    /** "Klauteren-over Hooibalen" etc.: walk onto the start tile, then the scripted crossing. */
    public static final class Over implements GsActie {
        final DorpPlekken.Plek pl;
        final Obstakel o;
        private int tickNr = -1;
        private boolean faalt;
        @Nullable
        private Vec3 basis;
        private BlockPos startTile = BlockPos.ZERO;

        public Over(DorpPlekken.Plek pl, Obstakel o) {
            this.pl = pl;
            this.o = o;
        }

        @Override
        public Stand tick(ServerPlayer p, long tick) {
            if (tickNr < 0) {
                BlockPos voor = GsTick.loper(p).tile;
                GsBeweging.Uitkomst u = GsBeweging.naar(p, pl::vanaf, pl.anker, pl.id);
                if (u == GsBeweging.Uitkomst.ONDERWEG || u == GsBeweging.Uitkomst.AANGEKOMEN && !voor.equals(GsTick.loper(p).tile)) {
                    return Stand.BEZIG;   // (arrived by walking this tick: the crossing starts next tick)
                }
                if (u == GsBeweging.Uitkomst.VAST) {
                    GsBericht.stuur(p, "gui.guhs.guhscape.kan_er_niet_bij");
                    return Stand.KLAAR;
                }
                if (lv(p) < o.level) {
                    GsBericht.stuur(p, Component.translatable("gui.guhs.guhscape.dorp.baan.te_laag", o.level));
                    return Stand.KLAAR;
                }
                startTile = GsTick.loper(p).tile;
                basis = new Vec3(pl.anker.getX() + 0.5, GsBeweging.stand(p.level(), pl.anker).y, pl.anker.getZ() + 0.5);
                faalt = o.kanFalen() && p.getRandom().nextDouble() >= DorpKans.kans(o.laag, o.hoog, lv(p));
                tickNr = 0;
                GsTick.loper(p).kijkNaar(null);
                DorpBezig.zet(p, (faalt ? (int) Math.ceil(o.faalFrames[o.faalFrames.length - 1][0]) : o.ticks()) + 1, false);
                GsBericht.stuur(p, "gui.guhs.guhscape.dorp.baan.begin." + o.id);
            }
            tickNr++;
            double[][] fr = faalt ? o.faalFrames : o.frames;
            int n = (int) Math.ceil(fr[fr.length - 1][0]);
            List<Vec3> punten = punten(fr, basis, tickNr);
            boolean laatste = tickNr >= n;
            BlockPos tile = laatste ? pl.anker.offset(rel(faalt ? o.faalEind : o.eind, o.start)) : startTile;
            GsBeweging.beweegLangs(p, tile, punten);
            if (tickNr % 2 == 1) {
                p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            }
            if (!laatste) {
                if (faalt && tickNr == n / 2) {
                    p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.8f, 1.2f);
                }
                return Stand.BEZIG;
            }
            DorpBezig.vrij(p);
            if (faalt) {
                GsBericht.stuur(p, "gui.guhs.guhscape.dorp.baan.faal." + o.id);
                GsSchade.opSpeler(p, null, o.schadeMin + p.getRandom().nextInt(o.schadeMax - o.schadeMin + 1), GsAanvalType.ONWEERBAAR);
                return Stand.KLAAR;
            }
            klaar(p, pl, o);
            return Stand.KLAAR;
        }

        @Override
        public void gestopt(ServerPlayer p) {
            if (tickNr >= 0 && basis != null) {
                // (never left halfway: something stopped the script, e.g. logging out: put the guh on the end tile)
                GsBeweging.zet(p, pl.anker.offset(rel(faalt ? o.faalEind : o.eind, o.start)));
                DorpBezig.vrij(p);
            }
        }
    }

    private static BlockPos rel(int[] doel, int[] start) {
        return new BlockPos(doel[0] - start[0], doel[1] - start[1], doel[2] - start[2]);
    }

    /** Obstacle done: XP, the lap, maybe a golden feather. */
    static void klaar(ServerPlayer p, DorpPlekken.Plek pl, Obstakel o) {
        GsSkills.geefXp(p, GsSkill.BEHENDIGHEID, o.xp);
        nl.juiced.guhs.feature.guhscape.guhschool.GsTutorial.meld(p, "obstakel." + o.id);   // (golf 3 tutorial: listening hook)
        if (gedaan(p, o)) {
            GsSkills.geefXp(p, GsSkill.BEHENDIGHEID, RONDE_XP);
            GsBericht.stuur(p, "gui.guhs.guhscape.dorp.baan.ronde");
            if (p.level() instanceof ServerLevel sl && pl.plaats != DorpPlekken.Plaats.GS && p.getRandom().nextInt(3) == 0) {
                veertje(sl, pl.plaats);
            }
        }
    }

    /** A golden feather on a random start tile of the course (a ground item: "Pakken"). */
    static void veertje(ServerLevel sl, DorpPlekken.Plaats plaats) {
        BlockPos a = DorpPlekken.baan(plaats);
        Obstakel o = OBSTAKELS.get(sl.getRandom().nextInt(4));
        BlockPos t = a.offset(o.start[0] - 1, o.start[1], o.start[2] + (sl.getRandom().nextBoolean() ? 1 : -1));
        ItemEntity e = new ItemEntity(sl, t.getX() + 0.5, t.getY() + 0.1, t.getZ() + 0.5, DorpItems.stapel("gs_gouden_veertje", 1));
        e.setPickUpDelay(32767);
        e.setDeltaMovement(0, 0, 0);
        e.lifespan = 20 * 60 * 10;
        sl.addFreshEntity(e);
    }
}
