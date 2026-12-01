package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.juiced.guhs.feature.vadsrijk.ritme.Rooster;

/**
 * Het Piep Paradijs (piep-wezens): the residents of the basin. Cheap and bounded, like the no-man's-land animals
 * ({@code beestjes.NlBeestjes}): props ({@link PpDier}) that this class moves kinematically, only while a player is in the basin.
 * <ul>
 *   <li>the fixed homes ({@link PpPlaatsen#ALLE}): each has one group at a time while a player is within {@link #ZIEN} blocks;</li>
 *   <li>a few loose groups round every player (mice most, then Blubs and guhs, then the fluffies);</li>
 *   <li>at most {@link #MAX} creatures in all; a group goes when nobody is within {@link #WEG} blocks, or after {@link #LEVEN} ticks
 *       once nobody is close (so the rare variants get a new chance);</li>
 *   <li>besides these: the loose pieps and Blubs through the whole basin, with their own cap ({@link PpLosse}).</li>
 * </ul>
 * Nothing is saved, nothing breeds, nothing can be hurt, nothing changes a block. The four new creatures: {@link PpNieuw}, {@link PpPlonsje}.
 */
public final class PpBewoners {
    public static final int MAX = 150, ZIEN = 72, WEG = 108, LEVEN = 20 * 60 * 8, LOS_PER_SPELER = 3, AFSTAND = 18;
    /** Chance that a group has its rare member. */
    static final double KANS_GOUD = 0.025, KANS_REGENBOOG = 0.06, KANS_BABY = 0.22;
    /** The golden mouse in a loose group (2026-11-29): the many loose groups would make it far too easy to find at {@link #KANS_GOUD}. */
    static final double KANS_GOUD_LOS = 0.004;

    /** One creature of a group. */
    static final class Lid {
        final PpDier d;
        Vec3 pos;
        Vec3 doel;
        int pauze, t, toestand, sprongT = -1, sprongDuur;
        Vec3 van = Vec3.ZERO, naar = Vec3.ZERO;
        final double fase;

        Lid(PpDier d, double fase) {
            this.d = d;
            this.pos = d.position();
            this.doel = pos;
            this.fase = fase;
        }
    }

    /** One group at home. */
    public static final class Groep {
        final ServerLevel level;
        public final String sleutel;
        public final PpSoort soort;
        final Vec3 thuis;
        final int straal;
        final double waterY;
        final boolean los;
        final long sinds;
        final List<Lid> leden = new ArrayList<>();
        int t;
        /** A loose group of {@link PpLosse} (here and there in the basin). */
        boolean piep;
        /** Distance to the nearest player (refreshed every 10 ticks). */
        double dichtst;

        Groep(ServerLevel level, String sleutel, PpSoort soort, Vec3 thuis, int straal, double waterY, boolean los) {
            this.level = level;
            this.sleutel = sleutel;
            this.soort = soort;
            this.thuis = thuis;
            this.straal = straal;
            this.waterY = waterY;
            this.los = los;
            this.sinds = level.getGameTime();
        }

        public int aantal() {
            return leden.size();
        }

        public Vec3 thuis() {
            return thuis;
        }

        public List<PpDier> dieren() {
            return leden.stream().map(l -> l.d).toList();
        }
    }

    static final List<Groep> GROEPEN = new ArrayList<>();
    private static final List<PpZeepbel> BELLEN = new ArrayList<>();
    private static final Map<String, Long> OPNIEUW = new HashMap<>();
    private static final Map<UUID, Vec3> VORIGE = new HashMap<>();
    private static final Map<UUID, Double> SNEL = new HashMap<>();
    private static final Map<UUID, Integer> KALM = new HashMap<>();
    public static int gemaakt, weg;

    private PpBewoners() {
    }

    public static List<Groep> groepen() {
        return List.copyOf(GROEPEN);
    }

    public static int totaal() {
        int n = 0;
        for (Groep g : GROEPEN) {
            n += g.leden.size();
        }
        return n;
    }

    /** The homes' and random groups' creatures (the cap {@link #MAX}); the loose pieps have their own cap. */
    static int vast() {
        return totaal() - PpLosse.aantal();
    }

    static boolean wacht(String sleutel, long nu) {
        return OPNIEUW.getOrDefault(sleutel, 0L) > nu;
    }

    static void wachtTot(String sleutel, long tot) {
        OPNIEUW.put(sleutel, tot);
    }

    /** One loose group of {@link PpLosse}: exactly here. */
    @Nullable
    static Groep maakPiep(ServerLevel sl, String sleutel, PpSoort s, Vec3 v, int straal, int aantal) {
        Groep g = new Groep(sl, sleutel, s, v, straal, Double.NaN, false);
        g.piep = true;
        vul(sl, g, aantal, 1f, sl.getRandom());
        if (g.leden.isEmpty()) {
            return null;
        }
        GROEPEN.add(g);
        gemaakt++;
        return g;
    }

    // ---- players: how fast they move (walking 0.22 a tick, sneaking 0.07, sprinting 0.28, a mount more), how long they are calm ------

    static double snelheid(ServerPlayer p) {
        return SNEL.getOrDefault(p.getUUID(), 0.0);
    }

    /** Ticks this player has been (nearly) still or sneaking. */
    static int kalm(ServerPlayer p) {
        return KALM.getOrDefault(p.getUUID(), 0);
    }

    private static void meet(ServerLevel sl) {
        for (ServerPlayer p : sl.players()) {
            Vec3 nu = p.position(), v = VORIGE.put(p.getUUID(), nu);
            double d = v == null ? 0 : Math.min(2, nu.subtract(v).horizontalDistance());
            double s = SNEL.getOrDefault(p.getUUID(), 0.0) * 0.7 + d * 0.3;
            SNEL.put(p.getUUID(), s);
            KALM.merge(p.getUUID(), 1, (a, b) -> s < 0.085 ? Math.min(6000, a + 1) : 0);
        }
    }

    static void vergeet(ServerPlayer p) {
        VORIGE.remove(p.getUUID());
        SNEL.remove(p.getUUID());
        KALM.remove(p.getUUID());
        PpPlonsje.vergeet(p);
    }

    @Nullable
    static ServerPlayer dichtbij(ServerLevel sl, Vec3 v, double r) {
        ServerPlayer best = null;
        double b = r * r;
        for (ServerPlayer p : sl.players()) {
            double d = p.distanceToSqr(v);
            if (!p.isSpectator() && d < b) {
                b = d;
                best = p;
            }
        }
        return best;
    }

    // ---- the ground and the water -------------------------------------------------------------------------------------------------------

    /**
     * The floor a little creature stands on at x/z, searched from {@code op} blocks above y down to {@code neer} blocks below: the top
     * of the first block with a collision shape (slabs, stairs and paths count: half steps), NaN for water, leaves, fences or a wall.
     */
    static double vloer(Level l, double x, double y, double z, int op, int neer) {
        int bx = Mth.floor(x), bz = Mth.floor(z), top = Mth.floor(y + 0.01) + op;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int by = top; by >= top - op - neer; by--) {
            p.set(bx, by, bz);
            BlockState s = l.getBlockState(p);
            if (!s.getFluidState().isEmpty()) {
                return Double.NaN;
            }
            VoxelShape v = s.getCollisionShape(l, p);
            if (v.isEmpty()) {
                continue;
            }
            double h = v.max(Direction.Axis.Y);
            if (h > 1.01 || s.is(BlockTags.LEAVES)) {
                return Double.NaN;
            }
            if (by == top && !l.getBlockState(p.above()).getCollisionShape(l, p.above()).isEmpty()) {
                return Double.NaN;
            }
            return by + h;
        }
        return Double.NaN;
    }

    /** The water's top (where floaters sit) at x/z near y, with at least {@code diep} blocks of water; NaN when it is not open water. */
    static double water(Level l, double x, double y, double z, int diep) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int by = Mth.floor(y) + 5; by >= Mth.floor(y) - 9; by--) {
            p.set(bx, by, bz);
            BlockState s = l.getBlockState(p);
            if (s.getFluidState().is(FluidTags.WATER)) {
                for (int i = 1; i < diep; i++) {
                    p.set(bx, by - i, bz);
                    if (!l.getFluidState(p).is(FluidTags.WATER)) {
                        return Double.NaN;
                    }
                }
                return by + 0.88;
            }
            if (!s.getCollisionShape(l, p).isEmpty()) {
                return Double.NaN;
            }
        }
        return Double.NaN;
    }

    /** Water right here (for a swimmer's next step)? */
    static boolean inWater(Level l, double x, double waterY, double z, int diep) {
        for (int i = 0; i < diep; i++) {
            if (!l.getFluidState(BlockPos.containing(x, waterY - 0.3 - i, z)).is(FluidTags.WATER)) {
                return false;
            }
        }
        return true;
    }

    static boolean aanWater(Level l, double x, double y, double z) {
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}}) {
            for (int dy = -1; dy <= 0; dy++) {
                if (l.getFluidState(BlockPos.containing(x + d[0], y - 0.5 + dy, z + d[1])).is(FluidTags.WATER)) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---- the tick ------------------------------------------------------------------------------------------------------------------------

    static void tick(ServerLevel sl) {
        meet(sl);
        long nu = sl.getGameTime();
        if (nu % 40 == 17) {
            beheer(sl, nu);
        }
        beweegAlles(sl);
    }

    /** Moves every group of this level (tests call it for their own level). */
    static void beweegAlles(ServerLevel sl) {
        BELLEN.removeIf(PpZeepbel::isRemoved);
        for (Iterator<Groep> it = GROEPEN.iterator(); it.hasNext(); ) {
            Groep g = it.next();
            if (g.level != sl) {
                continue;
            }
            g.leden.removeIf(l -> l.d.isRemoved());
            if (g.leden.isEmpty()) {
                it.remove();
                continue;
            }
            g.t++;
            if (g.t % 10 == 1) {
                g.dichtst = afstand(sl.players(), g.thuis);
            }
            if (g.piep) {
                int n = g.dichtst < 40 ? PpLosse.STAP : 4;
                if ((g.t + (g.sleutel.hashCode() & 3)) % n == 0) {
                    PpLosse.beweeg(sl, g, sl.getRandom(), n);
                }
                piepje(sl, g, sl.getRandom());
            } else if (g.t % 4 == 0 || g.dichtst < 64 + g.straal) {
                beweeg(sl, g, sl.getRandom());
            }
        }
    }

    static boolean nacht(ServerLevel sl) {
        return Rooster.nacht(sl);
    }

    /** Every 2 s: groups away, the homes near players, the loose groups. */
    static void beheer(ServerLevel sl, long nu) {
        List<ServerPlayer> spelers = new ArrayList<>();
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && PpPlaatsen.inBekken(p.getX(), p.getZ())) {
                spelers.add(p);
            }
        }
        boolean nacht = nacht(sl);
        for (Iterator<Groep> it = GROEPEN.iterator(); it.hasNext(); ) {
            Groep g = it.next();
            if (g.level != sl) {
                continue;
            }
            double best = afstand(spelers, g.thuis);
            if (best > (g.piep ? PpLosse.WEG : WEG) || nu - g.sinds > LEVEN && best > 48 || g.soort.gedrag == PpSoort.Gedrag.FEE && !nacht) {
                if (g.soort.gedrag == PpSoort.Gedrag.FEE) {
                    for (Lid l : g.leden) {
                        sl.sendParticles(ParticleTypes.END_ROD, l.pos.x, l.pos.y + 0.4, l.pos.z, 4, 0.1, 0.2, 0.1, 0.03);
                    }
                }
                ruim(g);
                it.remove();
                weg++;
            }
        }
        if (spelers.isEmpty()) {
            return;
        }
        int nieuw = 0;
        for (PpPlaatsen.Thuis h : PpPlaatsen.ALLE) {
            if (nieuw >= 5 || vast() + h.aantal() > MAX) {
                break;
            }
            if (h.soort().gedrag == PpSoort.Gedrag.FEE && !nacht || OPNIEUW.getOrDefault(h.sleutel(), 0L) > nu || heeft(sl, h.sleutel())) {
                continue;
            }
            Vec3 c = Vec3.atBottomCenterOf(h.plek());
            if (afstand(spelers, c) > ZIEN) {
                continue;
            }
            if (maak(sl, h.sleutel(), h.soort(), c, h.straal(), h.aantal(), h.schaal(), false) == null) {
                OPNIEUW.put(h.sleutel(), nu + 200);   // (no room there, or not loaded yet: again in 10 s)
            } else {
                nieuw++;
            }
        }
        for (ServerPlayer p : spelers) {
            long rond = GROEPEN.stream().filter(g -> g.los && g.level == sl && g.thuis.distanceToSqr(p.position()) < 64 * 64).count();
            if (rond < LOS_PER_SPELER && vast() + 4 <= MAX && sl.getRandom().nextInt(3) == 0) {
                probeerLos(sl, p, sl.getRandom());
            }
        }
        PpLosse.beheer(sl, spelers, nu);
        if (OPNIEUW.size() > 400) {
            OPNIEUW.values().removeIf(t -> t < nu);
        }
    }

    static boolean heeft(ServerLevel sl, String sleutel) {
        for (Groep g : GROEPEN) {
            if (g.level == sl && g.sleutel.equals(sleutel)) {
                return true;
            }
        }
        return false;
    }

    static double afstand(List<ServerPlayer> spelers, Vec3 v) {
        double best = Double.MAX_VALUE;
        for (ServerPlayer p : spelers) {
            if (!p.isSpectator()) {
                best = Math.min(best, p.distanceToSqr(v));
            }
        }
        return Math.sqrt(best);
    }

    /** The loose groups' kinds (weight): the tiers of the design. */
    private static final PpSoort[] LOS = {PpSoort.MUISJE, PpSoort.MUISJE, PpSoort.MUISJE, PpSoort.MUISJE, PpSoort.MUISJE, PpSoort.BLUB, PpSoort.BLUB, PpSoort.BLUB,
            PpSoort.GUH, PpSoort.GUH, PpSoort.BABYGUH, PpSoort.GUH_KONIJNTJE, PpSoort.GUH_KONIJNTJE, PpSoort.KNABBELVLINDERTJE, PpSoort.KNABBELVLINDERTJE,
            PpSoort.PLUISEEKHOORNTJE, PpSoort.LIEVEHEERSBEESTJE, PpSoort.PLUISVINKJE};

    static void probeerLos(ServerLevel sl, ServerPlayer p, RandomSource r) {
        for (int poging = 0; poging < 6; poging++) {
            double a = r.nextDouble() * Math.PI * 2, d = 22 + r.nextDouble() * 26;
            double x = p.getX() + Math.cos(a) * d, z = p.getZ() + Math.sin(a) * d;
            if (!PpPlaatsen.inBekken(x, z) || GROEPEN.stream().anyMatch(g -> g.level == sl && vlak(g.thuis, x, z) < AFSTAND * AFSTAND)) {
                continue;
            }
            PpSoort s = LOS[r.nextInt(LOS.length)];
            if (maak(sl, "los:" + gemaakt, s, new Vec3(x, p.getY(), z), 10, 2 + r.nextInt(3), 1f, true) != null) {
                return;
            }
        }
    }

    private static double vlak(Vec3 v, double x, double z) {
        return (v.x - x) * (v.x - x) + (v.z - z) * (v.z - z);
    }

    // ---- making a group --------------------------------------------------------------------------------------------------------------------

    /** Makes a group of this kind near {@code bij} (searching its habitat nearby). Null when nothing fits. */
    @Nullable
    public static Groep maak(ServerLevel sl, String sleutel, PpSoort s, Vec3 bij, int straal, int aantal, float schaal, boolean los) {
        RandomSource r = sl.getRandom();
        int zoek = Math.max(3, Math.min(straal, 16));
        for (int poging = 0; poging < 20; poging++) {
            double x = bij.x + (poging == 0 ? 0 : (r.nextDouble() * 2 - 1) * zoek), z = bij.z + (poging == 0 ? 0 : (r.nextDouble() * 2 - 1) * zoek);
            if (!sl.isLoaded(BlockPos.containing(x, bij.y, z))) {
                continue;
            }
            double y, wy = Double.NaN;
            if (s.gedrag.water()) {
                wy = water(sl, x, bij.y, z, s.gedrag == PpSoort.Gedrag.EEND || s.gedrag == PpSoort.Gedrag.ONDIEP ? 1 : 2);
                y = wy;
            } else {
                y = vloer(sl, x, bij.y, z, 5, 8);
                if (s.gedrag == PpSoort.Gedrag.FEE && Double.isNaN(y)) {
                    y = water(sl, x, bij.y, z, 1);
                }
                if (s.gedrag == PpSoort.Gedrag.OEVER && !Double.isNaN(y) && !aanWater(sl, x, y, z)) {
                    continue;
                }
            }
            if (Double.isNaN(y)) {
                continue;
            }
            Groep g = new Groep(sl, sleutel, s, new Vec3(x, y, z), straal, wy, los);
            vul(sl, g, aantal, schaal, r);
            if (g.leden.isEmpty()) {
                return null;
            }
            GROEPEN.add(g);
            gemaakt++;
            return g;
        }
        return null;
    }

    private static void lid(Groep g, PpSoort s, Vec3 v, int variant, float schaal, RandomSource r) {
        PpDier d = PpDier.maak(g.level, s, v, r.nextFloat() * 360, variant, schaal);
        if (d != null) {
            Lid l = new Lid(d, r.nextDouble() * Math.PI * 2);
            l.pauze = 10 + r.nextInt(60);
            g.leden.add(l);
        }
    }

    private static void vul(ServerLevel sl, Groep g, int n, float schaal, RandomSource r) {
        PpSoort s = g.soort;
        for (int i = 0; i < n; i++) {
            PpSoort dit = s;
            if (i == 0 && s == PpSoort.MUISJE && schaal == 1f && r.nextDouble() < (g.piep ? KANS_GOUD_LOS : KANS_GOUD) && !bestaat(sl, PpSoort.GOUDEN_MUISJE)) {
                dit = PpSoort.GOUDEN_MUISJE;
            } else if (i == 0 && s == PpSoort.BLUB && r.nextDouble() < KANS_REGENBOOG && !bestaat(sl, PpSoort.REGENBOOG_BLUB)) {
                dit = PpSoort.REGENBOOG_BLUB;
            }
            boolean eend = s.gedrag == PpSoort.Gedrag.EEND;
            float k = eend && i > 0 ? 0.55f : schaal;
            Vec3 v = g.thuis;
            if (i > 0 && !eend) {
                for (int t = 0; t < 5; t++) {
                    double x = g.thuis.x + (r.nextDouble() * 2 - 1) * Math.min(4, g.straal), z = g.thuis.z + (r.nextDouble() * 2 - 1) * Math.min(4, g.straal);
                    double y = s.gedrag.water() ? (inWater(sl, x, g.waterY, z, 1) ? g.waterY : Double.NaN) : vloer(sl, x, g.thuis.y, z, 2, 3);
                    if (!Double.isNaN(y)) {
                        v = new Vec3(x, y, z);
                        break;
                    }
                }
            } else if (eend) {
                v = g.thuis.add(-i * 0.7, 0, 0);
            }
            if (s.gedrag == PpSoort.Gedrag.VIS || s.gedrag == PpSoort.Gedrag.ONDIEP) {
                v = v.add(0, -0.6, 0);
            } else if (s.gedrag == PpSoort.Gedrag.FEE) {
                v = v.add(0, 1.5 + r.nextDouble(), 0);
            }
            lid(g, dit, v, eend ? (i == 0 ? 0 : 1) : dit.variant(r), k, r);
        }
        if (s == PpSoort.PLUISEENHOORNTJE && r.nextDouble() < KANS_BABY && !bestaat(sl, PpSoort.BABY_EENHOORNTJE)) {
            lid(g, PpSoort.BABY_EENHOORNTJE, g.thuis, 0, 1f, r);
        }
        if (s == PpSoort.PLONSJE) {
            PpPlonsje.begin(g);
        }
    }

    static boolean bestaat(ServerLevel sl, PpSoort s) {
        for (Groep g : GROEPEN) {
            if (g.level == sl) {
                for (Lid l : g.leden) {
                    if (l.d.soort() == s && !l.d.isRemoved()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    static void ruim(Groep g) {
        for (Lid l : g.leden) {
            if (!l.d.isRemoved()) {
                l.d.discard();
            }
        }
        g.leden.clear();
    }

    /** Dev / tests / server stop: every group (and bubble) away. */
    public static int alleWeg() {
        int n = GROEPEN.size();
        GROEPEN.forEach(PpBewoners::ruim);
        GROEPEN.clear();
        BELLEN.forEach(b -> {
            if (!b.isRemoved()) {
                b.discard();
            }
        });
        BELLEN.clear();
        OPNIEUW.clear();
        return n;
    }

    // ---- bubbles --------------------------------------------------------------------------------------------------------------------------

    static int bellen(ServerLevel sl) {
        BELLEN.removeIf(PpZeepbel::isRemoved);
        return (int) BELLEN.stream().filter(b -> b.level() == sl).count();
    }

    /** (1.11.6, the tracker) the nearest one of these near you that shows itself, else (not for the night ones) its nearest home. */
    static Map<String, BlockPos> dichtst(ServerPlayer p, PpSoort s, boolean thuis) {
        BlockPos beste = null;
        double d = Double.MAX_VALUE;
        for (Groep g : GROEPEN) {
            if (g.level != p.level()) {
                continue;
            }
            for (Lid l : g.leden) {
                double a = l.d.distanceToSqr(p);
                if (l.d.soort() == s && !l.d.isRemoved() && a < d && PpPlaatsen.inBekken(l.d.getX(), l.d.getZ())) {
                    d = a;
                    beste = l.d.blockPosition();
                }
            }
        }
        if (beste == null && thuis) {
            for (PpPlaatsen.Thuis t : PpPlaatsen.ALLE) {
                double a = t.plek().distToCenterSqr(p.position());
                if (t.soort() == s && a < d) {
                    d = a;
                    beste = t.plek();
                }
            }
        }
        return beste == null ? Map.of() : Map.of(s.id(), beste);
    }

    /** (1.11.6, the tracker) the nearest soap bubble, else the creature that blows them (only by day, with you close to it). */
    static Map<String, BlockPos> dichtsteBel(ServerPlayer p) {
        PpZeepbel beste = null;
        for (PpZeepbel b : BELLEN) {
            if (!b.isRemoved() && b.level() == p.level() && PpPlaatsen.inBekken(b.getX(), b.getZ())
                    && (beste == null || b.distanceToSqr(p) < beste.distanceToSqr(p))) {
                beste = b;
            }
        }
        return beste != null ? Map.of("bel", beste.blockPosition()) : dichtst(p, PpSoort.BELLENDRAAKJE, false);
    }

    static void bel(PpZeepbel b) {
        BELLEN.add(b);
    }

    // ---- players and creatures ------------------------------------------------------------------------------------------------------------

    @Nullable
    private static Groep groepVan(PpDier d) {
        for (Groep g : GROEPEN) {
            for (Lid l : g.leden) {
                if (l.d == d) {
                    return g;
                }
            }
        }
        return null;
    }

    @Nullable
    private static Lid lidVan(Groep g, PpDier d) {
        for (Lid l : g.leden) {
            if (l.d == d) {
                return l;
            }
        }
        return null;
    }

    /** It was petted: it stops, looks at you and enjoys it. */
    static void geaaid(ServerPlayer p, PpDier d) {
        Groep g = groepVan(d);
        Lid l = g == null ? null : lidVan(g, d);
        d.kijk(p.position());
        if (l != null) {
            l.pauze = Math.max(l.pauze, 60);
            if (g.soort.gedrag == PpSoort.Gedrag.PLONS) {
                PpPlonsje.geaaid(l);
            }
        }
    }

    /** Somebody hit it: it is startled (no damage). */
    static void schrik(PpDier d, ServerPlayer p) {
        Groep g = groepVan(d);
        Lid l = g == null ? null : lidVan(g, d);
        if (l == null) {
            return;
        }
        if (g.soort.gedrag == PpSoort.Gedrag.PLONS) {
            PpPlonsje.duik(g, l);
        } else {
            Vec3 weg = l.pos.subtract(p.position()).multiply(1, 0, 1);
            weg = weg.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : weg.normalize();
            l.doel = l.pos.add(weg.scale(5));
            l.pauze = 0;
            if (g.soort.gedrag == PpSoort.Gedrag.EENHOORN) {
                PpNieuw.vlucht(g, l, p);
            }
        }
    }

    /** Right-click with something tasty (only Plonsje eats from your hand). */
    static boolean voer(ServerPlayer p, PpDier d) {
        if (d.soort() != PpSoort.PLONSJE) {
            return false;
        }
        Groep g = groepVan(d);
        Lid l = g == null ? null : lidVan(g, d);
        return l != null && PpPlonsje.voer(p, l);
    }

    // ---- moving -----------------------------------------------------------------------------------------------------------------------------

    static void beweeg(ServerLevel sl, Groep g, RandomSource r) {
        switch (g.soort.gedrag) {
            case LOOP -> lopen(sl, g, r, snel(g.soort));
            case MUIS -> {
                nieuwsgierig(sl, g, r);
                lopen(sl, g, r, 0.085);
            }
            case SLOOM -> lopen(sl, g, r, 0.014);
            case ZWEEF -> lopen(sl, g, r, 0.035);
            case OEVER -> oever(sl, g, r);
            case VOGEL -> vogel(sl, g, r);
            case VLINDER -> vlinder(sl, g);
            case EEND -> eend(sl, g, r);
            case VIS -> vis(sl, g, r, 2, 0.06);
            case ONDIEP -> vis(sl, g, r, 1, 0.035);
            case EENHOORN -> PpNieuw.eenhoorn(sl, g, r);
            case DRAAK -> PpNieuw.draak(sl, g, r);
            case FEE -> PpNieuw.fee(sl, g, r);
            case PLONS -> PpPlonsje.tik(sl, g, r);
        }
        piepje(sl, g, r);
    }

    /** Its sound now and then, for a player nearby. */
    private static void piepje(ServerLevel sl, Groep g, RandomSource r) {
        if (g.t % 120 == (g.sleutel.hashCode() & 63) && r.nextInt(3) == 0 && !g.leden.isEmpty() && g.dichtst < 24 && g.soort.gedrag != PpSoort.Gedrag.PLONS
                && !(nacht(sl) && g.soort.gedrag != PpSoort.Gedrag.FEE)) {
            PpAlbum.geluid(sl, g.leden.get(r.nextInt(g.leden.size())).d, 0.35f);
        }
    }

    private static double snel(PpSoort s) {
        return switch (s) {
            case PLUISEEKHOORNTJE, GUH_KONIJNTJE -> 0.1;
            case HERTGUHTJE -> 0.06;
            case PLUISEGELTJE, LIEVEHEERSBEESTJE, BABYGUH -> 0.035;
            default -> 0.05;
        };
    }

    /** One step over land towards the goal. 1 = there, 0 = on the way, -1 = blocked (a wall, water, a drop). */
    static int stap(Level l, Lid m, Vec3 doel, double snel, double maxStap) {
        double dx = doel.x - m.pos.x, dz = doel.z - m.pos.z, len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.12) {
            return 1;
        }
        double k = Math.min(1, snel / len);
        double nx = m.pos.x + dx * k, nz = m.pos.z + dz * k;
        double ny = vloer(l, nx, m.pos.y, nz, 1, 2);
        if (Double.isNaN(ny) || Math.abs(ny - m.pos.y) > maxStap) {
            return -1;
        }
        m.pos = new Vec3(nx, ny, nz);
        return k >= 1 ? 1 : 0;
    }

    /** A random spot near home (or near its own place when home is far). */
    static Vec3 doel(Groep g, Lid l, RandomSource r, double straal) {
        Vec3 c = l.pos.distanceToSqr(g.thuis) > g.straal * g.straal ? g.thuis : l.pos.lerp(g.thuis, 0.35);
        return new Vec3(c.x + (r.nextDouble() * 2 - 1) * straal, c.y, c.z + (r.nextDouble() * 2 - 1) * straal);
    }

    /** Strolling: to a spot, a pause with a little action, at night mostly sleeping. */
    static void lopen(ServerLevel sl, Groep g, RandomSource r, double snel) {
        boolean nacht = nacht(sl);
        for (Lid l : g.leden) {
            PpSoort s = l.d.soort();
            if (l.pauze > 0) {
                l.pauze--;
            } else {
                int uit = stap(sl, l, l.doel, snel, 1.02);
                if (uit == 0) {
                    l.d.anim(s.look.loop());
                } else {
                    boolean slaapt = nacht && s != PpSoort.MUISJE && r.nextInt(4) != 0;
                    List<String> rust = s.look.rust();
                    String a = slaapt ? s.look.slaap() : rust.get(r.nextInt(rust.size()));
                    l.d.anim(a);
                    l.pauze = slaapt ? 400 + r.nextInt(400) : a.equals(s.look.idle()) ? 40 + r.nextInt(120) : 30 + r.nextInt(50);
                    l.doel = doel(g, l, r, Math.max(2, g.straal * (uit < 0 ? 0.4 : 0.6)));
                }
            }
            double hoog = g.soort.gedrag == PpSoort.Gedrag.ZWEEF ? 0.45 + Math.sin((g.t + l.fase * 30) * 0.05) * 0.12 : 0;
            Vec3 v = l.pos.add(0, hoog, 0);
            if (l.pauze > 0 && hoog == 0) {
                if (l.d.position().distanceToSqr(v) > 1e-4) {
                    l.d.setPos(v);
                }
            } else {
                l.d.zet(v);
            }
        }
    }

    /** Mice run up to a player who stands still for a moment. */
    private static void nieuwsgierig(ServerLevel sl, Groep g, RandomSource r) {
        if (g.t % 30 != 0 || nacht(sl) && r.nextBoolean()) {
            return;
        }
        ServerPlayer p = dichtbij(sl, g.thuis, g.straal + 9);
        if (p == null || kalm(p) < 40) {
            return;
        }
        for (Lid l : g.leden) {
            if (r.nextInt(3) == 0 && l.pos.distanceToSqr(p.position()) > 6 && l.pos.distanceToSqr(p.position()) < 144 && Math.abs(l.pos.y - p.getY()) < 3) {
                double a = r.nextDouble() * Math.PI * 2;
                l.doel = p.position().add(Math.cos(a) * 1.5, 0, Math.sin(a) * 1.5);
                l.pauze = 0;
            }
        }
    }

    private static boolean springt(Lid l, double hoog) {
        if (l.sprongT < 0) {
            return false;
        }
        l.sprongT++;
        double f = Math.min(1, l.sprongT / (double) l.sprongDuur);
        l.d.zet(l.van.lerp(l.naar, f).add(0, Math.sin(f * Math.PI) * hoog, 0));
        if (f >= 1) {
            l.sprongT = -1;
            l.pos = l.naar;
        }
        return true;
    }

    private static void sprong(Lid l, Vec3 naar, int duur) {
        l.van = l.pos;
        l.naar = naar;
        l.sprongT = 0;
        l.sprongDuur = duur;
    }

    /** Frogs: hop along the bank, croak now and then. */
    private static void oever(ServerLevel sl, Groep g, RandomSource r) {
        for (Lid l : g.leden) {
            PpSoort s = l.d.soort();
            if (springt(l, 0.6)) {
                if (l.sprongT < 0) {
                    l.d.anim(s.look.idle());
                }
                continue;
            }
            if (--l.pauze > 0) {
                continue;
            }
            l.pauze = 60 + r.nextInt(160);
            if (r.nextInt(3) == 0) {
                l.d.anim("animation.kikkerguh.croak");
                continue;
            }
            double x = l.pos.x + r.nextDouble() * 6 - 3, z = l.pos.z + r.nextDouble() * 6 - 3, y = vloer(sl, x, l.pos.y, z, 2, 2);
            if (!Double.isNaN(y) && aanWater(sl, x, y, z) && vlak(g.thuis, x, z) < g.straal * g.straal) {
                l.d.anim(s.look.loop());
                sprong(l, new Vec3(x, y, z), 10);
            } else {
                l.d.anim(s.look.idle());
            }
        }
    }

    /** Finches: hop and peck, now and then a flight to another spot. */
    private static void vogel(ServerLevel sl, Groep g, RandomSource r) {
        for (Lid l : g.leden) {
            PpSoort s = l.d.soort();
            if (springt(l, l.sprongDuur > 20 ? 3.2 : 0.35)) {
                if (l.sprongT < 0) {
                    l.d.anim(s.look.idle());
                }
                continue;
            }
            if (--l.pauze > 0) {
                continue;
            }
            l.pauze = 30 + r.nextInt(90);
            boolean vlieg = r.nextInt(5) == 0;
            double d = vlieg ? g.straal : 1.5;
            Vec3 c = vlieg ? g.thuis : l.pos;
            double x = c.x + (r.nextDouble() * 2 - 1) * d, z = c.z + (r.nextDouble() * 2 - 1) * d, y = vloer(sl, x, c.y, z, vlieg ? 4 : 1, vlieg ? 5 : 1);
            if (Double.isNaN(y) || r.nextInt(3) == 0) {
                l.d.anim(s.look.rust().get(r.nextInt(s.look.rust().size())));
                continue;
            }
            Vec3 naar = new Vec3(x, y, z);
            l.d.anim(vlieg ? "animation.pluisvinkje.fly" : s.look.loop());
            sprong(l, naar, vlieg ? 24 + (int) (naar.distanceTo(l.pos) * 2.5) : 8);
        }
    }

    private static void vlinder(ServerLevel sl, Groep g) {
        for (Lid l : g.leden) {
            if (l.pauze > 0 && l.d.bezig()) {
                continue;
            }
            double t = g.t * 0.025 + l.fase;
            double x = g.thuis.x + Math.cos(t) * 3 + Math.sin(t * 2.3 + l.fase) * 1.4, z = g.thuis.z + Math.sin(t * 1.3 + l.fase) * 3;
            double y = vloer(sl, x, g.thuis.y, z, 3, 5);
            double hoog = (Double.isNaN(y) ? g.thuis.y + 0.5 : y) + 1.0 + Math.sin(t * 3) * 0.5;
            double ny = l.pos.y + Mth.clamp(hoog - l.pos.y, -0.08, 0.08);
            if (Math.abs(ny - hoog) > 3) {
                ny = hoog;
            }
            l.pos = new Vec3(x, ny, z);
            l.d.zet(l.pos);
        }
    }

    /** A random goal on the same water. */
    @Nullable
    static Vec3 waterDoel(ServerLevel sl, Groep g, RandomSource r, double straal, int diep) {
        for (int i = 0; i < 8; i++) {
            double x = g.thuis.x + (r.nextDouble() * 2 - 1) * straal, z = g.thuis.z + (r.nextDouble() * 2 - 1) * straal;
            if (inWater(sl, x, g.waterY, z, diep) && sl.getFluidState(BlockPos.containing(x, g.waterY + 0.6, z)).isEmpty()) {
                return new Vec3(x, g.waterY, z);
            }
        }
        return null;
    }

    private static void eend(ServerLevel sl, Groep g, RandomSource r) {
        Lid moeder = g.leden.get(0);
        if (moeder.pauze > 0) {
            moeder.pauze--;
        } else if (zwem(sl, g, moeder, 0.045, 1, g.waterY)) {
            Vec3 d = waterDoel(sl, g, r, Math.min(9, g.straal), 1);
            moeder.doel = d != null ? d : g.thuis;
            moeder.pauze = 30 + r.nextInt(100);
        }
        moeder.d.zet(moeder.pos);
        Lid voor = moeder;
        for (int i = 1; i < g.leden.size(); i++) {
            Lid l = g.leden.get(i);
            Vec3 d = voor.pos.subtract(l.pos);
            if (d.lengthSqr() > 0.75 * 0.75) {
                l.pos = l.pos.add(d.normalize().scale(Math.min(0.065, d.length() - 0.7)));
            }
            l.d.zet(new Vec3(l.pos.x, g.waterY - 0.05, l.pos.z));
            voor = l;
        }
    }

    /** One swimming step; true = there, or the way is blocked (then pick a new goal). */
    static boolean zwem(Level sl, Groep g, Lid l, double snel, int diep, double y) {
        double dx = l.doel.x - l.pos.x, dz = l.doel.z - l.pos.z, len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.15) {
            return true;
        }
        double k = Math.min(1, snel / len), nx = l.pos.x + dx * k, nz = l.pos.z + dz * k;
        if (!inWater(sl, nx, g.waterY, nz, diep)) {
            return true;
        }
        l.pos = new Vec3(nx, y, nz);
        return k >= 1;
    }

    private static void vis(ServerLevel sl, Groep g, RandomSource r, int diep, double snel) {
        for (Lid l : g.leden) {
            PpSoort s = l.d.soort();
            if (l.sprongT >= 0) {   // a little jump out of the water (koi)
                springt(l, 1.1);
                if (l.sprongT < 0) {
                    sl.sendParticles(ParticleTypes.SPLASH, l.pos.x, g.waterY, l.pos.z, 8, 0.2, 0.05, 0.2, 0.05);
                }
                continue;
            }
            if (l.pauze > 0) {
                l.pauze--;
                l.d.anim(s.look.idle());
                continue;
            }
            double y = g.waterY - 0.62 + Math.sin(g.t * 0.04 + l.fase) * 0.12;
            if (zwem(sl, g, l, snel, diep, y)) {
                Vec3 d = waterDoel(sl, g, r, Math.min(10, g.straal), diep);
                l.doel = d != null ? d : g.thuis;
                if (r.nextInt(3) == 0) {
                    l.pauze = 20 + r.nextInt(80);
                }
            } else if (s.look.model().equals("koi") && r.nextInt(900) == 0) {
                Vec3 d = waterDoel(sl, g, r, 2, diep);
                if (d != null && vlak(l.pos, d.x, d.z) < 9) {
                    sl.sendParticles(ParticleTypes.SPLASH, l.pos.x, g.waterY, l.pos.z, 6, 0.15, 0.05, 0.15, 0.05);
                    sprong(l, new Vec3(d.x, g.waterY - 0.6, d.z), 14);
                    continue;
                }
            }
            l.d.anim(s.look.loop());
            l.d.zet(l.pos);
        }
    }

    /** Dev: kind -> creatures now. */
    public static Map<PpSoort, Integer> telling() {
        Map<PpSoort, Integer> m = new LinkedHashMap<>();
        for (Groep g : GROEPEN) {
            for (Lid l : g.leden) {
                m.merge(l.d.soort(), 1, Integer::sum);
            }
        }
        return m;
    }
}
