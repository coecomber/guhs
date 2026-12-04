package nl.juiced.guhs.feature.vadsrijk.zone10.leven;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.beestjes.BeestjesRegistry;
import nl.juiced.guhs.feature.vadsrijk.beestjes.NlBeest;
import nl.juiced.guhs.feature.vadsrijk.indeling.GrauweNevel;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.ritme.Ritme;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;

/**
 * Zone 10, slice leven: the day of Onderdak and the shift change of Dieptal (SPELEN10 10.1, 10.2), on top of the shared town life
 * (walkers, gossip, newspaper: {@link Z10Steden}).
 * <ul>
 *   <li><b>Onderdak:</b> 07:00 the lantern chains go up (a rattle; Dichtbij yawns), 12:00 and 18:00 the soup bell (Kolenpan: "Wie wil er
 *   nog?", everybody: "IK!"), 20:00-22:00 the knitting hour round the campfire (a circle of knitters, needles ticking; Knus reads the names
 *   of who came in today), 22:00 the chains go down (Bertrand goes to lie outside).</li>
 *   <li><b>Dieptal:</b> every two game hours the shift change: the mine bell and the miners' choir at {@code zone10_koor_plek} (six
 *   figures sharing one model, notes over their heads) while the village plays the choir's song.</li>
 * </ul>
 * The figures are props ({@link BeestjesRegistry#FIGUUR}: never saved, no hitbox, seen from 8 chunks) and only exist while a player is near.
 * Lines: {@code vadsrijk.zone10leven.ritme.*}, to the players in the town (chat) or round the choir (action bar).
 */
public final class Z10Ritme {
    public static final int LAMPEN_OP = 1000, SOEP_1 = 6000, SOEP_2 = 12000, BREIUUR = 14000, LAMPEN_NEER = 16000, PLOEG = 2000;
    /** How long the choir stands there (ticks: a little longer than the song's first verse). */
    public static final int KOOR_DUUR = 20 * 40;
    /** Figures come only for a player this close (flat), and the lines reach this far. */
    public static final double BIJ = 56, HOOR = 72;
    static final String L = Z10LevenRegistry.L + "ritme.";
    static final String KOOR_MODEL = "vr_zone10_npc_mijnwerker1";
    static final String[] BREI_MODELLEN = {"vr_zone10_npc_vluchteling", "vr_zone10_npc_verzetslid0", "vr_zone10_npc_verzetslid1", "vr_zone10_npc_vluchteling",
            "vr_zone10_npc_vluchtelingkind"};

    private static long vorige = -1;
    private static long koorTot = -1, ikOp = -1;
    private static final List<NlBeest> KOOR = new ArrayList<>(), BREI = new ArrayList<>();
    /** Who came into Onderdak since the lamps went up (Knus reads them at the knitting hour). */
    static final Set<String> BINNEN = new LinkedHashSet<>();

    private Z10Ritme() {
    }

    /** Did the clock pass moment {@code m} going from {@code a} to {@code b} (0..23999, a normal step forward, wrapping at midnight)? */
    static boolean voorbij(long a, long b, long m) {
        long stap = Math.floorMod(b - a, 24000L);
        if (stap == 0 || stap > 400) {
            return false;   // (standing still, or a jump: /time set, a night's sleep: no bells for everything in between)
        }
        long d = Math.floorMod(m - a, 24000L);
        return d > 0 && d <= stap;
    }

    /** Which moments of Onderdak this step passes (in order). */
    static List<Integer> momenten(long a, long b) {
        List<Integer> l = new ArrayList<>();
        for (int m : new int[] {LAMPEN_OP, SOEP_1, SOEP_2, BREIUUR, LAMPEN_NEER}) {
            if (voorbij(a, b, m)) {
                l.add(m);
            }
        }
        return l;
    }

    /** Does this step pass a shift change of Dieptal (every two game hours)? */
    static boolean ploegwissel(long a, long b) {
        for (int m = 0; m < 24000; m += PLOEG) {
            if (voorbij(a, b, m)) {
                return true;
            }
        }
        return false;
    }

    /** Is it the knitting hour (20:00-22:00)? */
    static boolean breiuur(long tijd) {
        return tijd >= BREIUUR && tijd < LAMPEN_NEER;
    }

    static void tick(MinecraftServer server) {
        ServerLevel sl = server.getLevel(Vadsrijk.DIM);
        if (sl == null) {
            return;
        }
        if (GrauweNevel.OPEN.getAsInt() < Z10Ids.ZONE) {
            ruim();
            return;
        }
        long gt = sl.getGameTime();
        if (ikOp > 0 && gt >= ikOp) {
            ikOp = -1;
            zeg(sl, Z10Steden.ONDERDAK, "zone10_soepkeuken", L + "soep_ik", false);
        }
        if (gt % 20 != 7) {
            return;
        }
        long tijd = Ritme.tijd(sl);
        if (vorige >= 0) {
            for (int m : momenten(vorige, tijd)) {
                moment(sl, m);
            }
            if (ploegwissel(vorige, tijd)) {
                ploeg(sl, gt);
            }
        }
        vorige = tijd;
        for (ServerPlayer p : sl.players()) {
            Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(p.getX(), p.getY(), p.getZ());
            if (g != null && g.id().equals(Z10Steden.ONDERDAK)) {
                BINNEN.add(p.getGameProfile().name());
            }
        }
        koor(sl, gt);
        brei(sl, tijd, gt);
    }

    private static void moment(ServerLevel sl, int m) {
        switch (m) {
            case LAMPEN_OP -> {
                geluid(sl, "zone10_onderdak", Z10LevenRegistry.RATEL, 1f, 1.1f);
                zeg(sl, Z10Steden.ONDERDAK, "zone10_onderdak", L + "lampen_op", false);
                BINNEN.clear();
            }
            case SOEP_1, SOEP_2 -> {
                geluid(sl, "zone10_soepkeuken", Z10LevenRegistry.SOEPBEL, 1.4f, 1f);
                zeg(sl, Z10Steden.ONDERDAK, "zone10_soepkeuken", L + "soep", false);
                ikOp = sl.getGameTime() + 40;
            }
            case BREIUUR -> {
                String namen = String.join(", ", BINNEN);
                if (namen.isEmpty()) {
                    zeg(sl, Z10Steden.ONDERDAK, "zone10_kampvuur_onderdak", L + "breiuur_niemand", false);
                } else {
                    zeg(sl, Z10Steden.ONDERDAK, "zone10_kampvuur_onderdak", L + "breiuur", false, namen);
                }
            }
            case LAMPEN_NEER -> {
                geluid(sl, "zone10_onderdak", Z10LevenRegistry.RATEL, 1f, 0.8f);
                zeg(sl, Z10Steden.ONDERDAK, "zone10_onderdak", L + "lampen_neer", false);
            }
            default -> {
            }
        }
    }

    private static void ploeg(ServerLevel sl, long gt) {
        geluid(sl, "zone10_mijnbel", Z10LevenRegistry.MIJNBEL, 1.6f, 1f);
        zeg(sl, Z10Steden.DIEPTAL, "zone10_koor_plek", L + "ploegwissel." + sl.getRandom().nextInt(PLOEG_REGELS), true);
        koorTot = gt + KOOR_DUUR;
    }

    static final int PLOEG_REGELS = 4;

    // ---- the figures --------------------------------------------------------------------------------------------------------------

    private static void koor(ServerLevel sl, long gt) {
        BlockPos plek = Z10WereldPlekken.plek("zone10_koor_plek");
        boolean moet = plek != null && gt < koorTot && spelerBij(sl, plek);
        if (!moet) {
            weg(KOOR);
            return;
        }
        KOOR.removeIf(NlBeest::isRemoved);
        if (KOOR.isEmpty()) {
            BlockPos naar = Z10WereldPlekken.plek("zone10_koor");
            for (Vec3 v : boog(sl, plek, naar, 6, 2.6)) {
                float yaw = naar == null ? 0 : (float) Math.toDegrees(Math.atan2(-(naar.getX() + 0.5 - v.x), naar.getZ() + 0.5 - v.z));
                NlBeest b = NlBeest.maak(BeestjesRegistry.FIGUUR.get(), sl, v, yaw, KOOR_MODEL, "textures/entity/" + KOOR_MODEL + ".png", KOOR_MODEL, "praat", 0.95f);
                if (b != null) {
                    KOOR.add(b);
                }
            }
        }
        RandomSource r = sl.getRandom();
        for (NlBeest b : KOOR) {
            if (r.nextInt(3) == 0) {
                b.anim(r.nextInt(4) == 0 ? "blij" : "praat");
            }
            sl.sendParticles(ParticleTypes.NOTE, b.getX(), b.getY() + 2.4, b.getZ(), 1, 0.2, 0.1, 0.2, r.nextDouble());
        }
    }

    private static void brei(ServerLevel sl, long tijd, long gt) {
        BlockPos vuur = Z10WereldPlekken.plek("zone10_kampvuur_onderdak");
        boolean moet = vuur != null && breiuur(tijd) && spelerBij(sl, vuur);
        if (!moet) {
            weg(BREI);
            return;
        }
        BREI.removeIf(NlBeest::isRemoved);
        if (BREI.isEmpty()) {
            int i = 0;
            for (Vec3 v : boog(sl, vuur, null, BREI_MODELLEN.length, 3.2)) {
                String m = BREI_MODELLEN[i++ % BREI_MODELLEN.length];
                float yaw = (float) Math.toDegrees(Math.atan2(-(vuur.getX() + 0.5 - v.x), vuur.getZ() + 0.5 - v.z));
                NlBeest b = NlBeest.maak(BeestjesRegistry.FIGUUR.get(), sl, v, yaw, m, "textures/entity/" + m + ".png", m, "idle",
                        m.endsWith("kind") ? 0.72f : 0.95f);
                if (b != null) {
                    BREI.add(b);
                }
            }
        }
        RandomSource r = sl.getRandom();
        if (!BREI.isEmpty() && gt % 60 == 7) {
            NlBeest b = BREI.get(r.nextInt(BREI.size()));
            b.anim(r.nextBoolean() ? "praat" : "idle");
            sl.playSound(null, b.blockPosition(), Z10LevenRegistry.BREI.get(), SoundSource.NEUTRAL, 0.5f, 0.9f + r.nextFloat() * 0.2f);
        }
    }

    /**
     * Up to {@code n} standing places on a circle of radius {@code straal} round {@code m} (a half circle facing {@code naar} when given, else a
     * whole one): each on a floor near m's height with two free blocks.
     */
    static List<Vec3> boog(ServerLevel sl, BlockPos m, @Nullable BlockPos naar, int n, double straal) {
        List<Vec3> l = new ArrayList<>();
        double kijk = naar == null ? 0 : Math.atan2(naar.getZ() - m.getZ(), naar.getX() - m.getX());
        for (int i = 0; i < n; i++) {
            double a = naar == null ? Math.PI * 2 * i / n : kijk + Math.PI + (i - (n - 1) / 2.0) * (Math.PI * 0.8 / Math.max(1, n - 1));
            double x = m.getX() + 0.5 + Math.cos(a) * straal, z = m.getZ() + 0.5 + Math.sin(a) * straal;
            Double y = vloer(sl, Mth.floor(x), m.getY(), Mth.floor(z));
            if (y != null) {
                l.add(new Vec3(x, y, z));
            }
        }
        return l;
    }

    @Nullable
    private static Double vloer(ServerLevel sl, int x, int y, int z) {
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos p = new BlockPos(x, y + dy, z);
            if (sl.getBlockState(p.below()).isSolidRender() && sl.getBlockState(p).getCollisionShape(sl, p).isEmpty()
                    && sl.getBlockState(p.above()).getCollisionShape(sl, p.above()).isEmpty() && sl.getFluidState(p).isEmpty()) {
                return (double) y + dy;
            }
        }
        return null;
    }

    private static boolean spelerBij(ServerLevel sl, BlockPos b) {
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && Math.abs(p.getY() - b.getY()) < 32 && p.distanceToSqr(b.getX() + 0.5, p.getY(), b.getZ() + 0.5) < BIJ * BIJ) {
                return true;
            }
        }
        return false;
    }

    private static void weg(List<NlBeest> l) {
        for (NlBeest b : l) {
            if (!b.isRemoved()) {
                b.discard();
            }
        }
        l.clear();
    }

    static void ruim() {
        weg(KOOR);
        weg(BREI);
        koorTot = -1;
    }

    private static void geluid(ServerLevel sl, String plek, net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> s,
            float vol, float pitch) {
        BlockPos b = Z10WereldPlekken.plek(plek);
        if (b != null && spelerBij(sl, b)) {
            sl.playSound(null, b, s.get(), SoundSource.AMBIENT, vol, pitch);
        }
    }

    /** A line to the players in this town (or round the anchor): chat, or the action bar for the frequent ones. */
    private static void zeg(ServerLevel sl, String stad, String plek, String key, boolean balk, Object... args) {
        BlockPos b = Z10WereldPlekken.plek(plek);
        if (b == null) {
            return;
        }
        Component c = Component.translatable(key, args).withStyle(ChatFormatting.GOLD);
        for (ServerPlayer p : sl.players()) {
            Z10WereldPlekken.Gebied g = Z10WereldPlekken.gebied(p.getX(), p.getY(), p.getZ());
            boolean daar = g != null && g.id().equals(stad)
                    || Math.abs(p.getY() - b.getY()) < 32 && p.distanceToSqr(b.getX() + 0.5, p.getY(), b.getZ() + 0.5) < HOOR * HOOR;
            if (daar) {
                p.sendSystemMessage(c, balk);
            }
        }
    }

    /** Dev: the figures now. */
    static String stand() {
        return "koor " + KOOR.size() + " (tot " + koorTot + "), breikring " + BREI.size() + ", binnen vandaag: " + BINNEN;
    }

    /** Dev: the shift change right now. */
    static void ploegNu(ServerLevel sl) {
        ploeg(sl, sl.getGameTime());
    }

    /** Dev: a moment of Onderdak right now. */
    static void momentNu(ServerLevel sl, int m) {
        moment(sl, m);
    }
}
