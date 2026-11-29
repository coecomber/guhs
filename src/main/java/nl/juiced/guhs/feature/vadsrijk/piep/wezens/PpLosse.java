package nl.juiced.guhs.feature.vadsrijk.piep.wezens;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;

/**
 * Test client 5: ordinary Pieppiepmuisjes through the WHOLE basin, here and there (singles, pairs, little families), and now and then
 * a lone Blub (about 1 per 9 mouse spots). The busy quarters keep their own groups ({@link PpPlaatsen}).
 * <p>The basin is a jittered grid of {@link #CEL}-block cells; a smooth noise leaves some cells empty (natural clusters and gaps) and a
 * cell's number picks what lives there, a bit different every game day. A cell comes alive only within {@link #ZIEN} blocks of a player,
 * on grass/earth (never on a road, a roof or in water), nearest first, and goes beyond {@link #WEG}. Own cap {@link #MAX} (apart from
 * the homes' {@link PpBewoners#MAX}). Cheap: they think every {@link #STAP} ticks (every 4 when nobody is close), pause long, no
 * pathfinding.
 */
final class PpLosse {
    static final int CEL = 24, ZIEN = 66, WEG = 92, MAX = 120, STAP = 2;
    /** One cell in so many is a Blub's. */
    static final int BLUB_OP = 10;

    /** What lives in a cell: its middle (jittered), kind, how many. */
    record Cel(int cx, int cz, double x, double z, PpSoort soort, int aantal) {
        String sleutel() {
            return "piep:" + cx + ":" + cz;
        }
    }

    private PpLosse() {
    }

    private static long hash(int cx, int cz, long dag) {
        long h = cx * 341873128712L + cz * 132897987541L + dag * 2654435761L + 0x5A17L;
        h = (h ^ (h >>> 31)) * 0x7FB5D329728EA185L;
        h = (h ^ (h >>> 27)) * 0x81DADEF4BC2DD44DL;
        return h ^ (h >>> 33);
    }

    /** Smooth noise 0..1 (clusters and quiet corners). */
    private static double ruis(double x, double z) {
        int ix = Mth.floor(x), iz = Mth.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        return Mth.lerp(fz, Mth.lerp(fx, punt(ix, iz), punt(ix + 1, iz)), Mth.lerp(fx, punt(ix, iz + 1), punt(ix + 1, iz + 1)));
    }

    private static double punt(int x, int z) {
        return (hash(x, z, 77) & 0xFFFF) / 65535.0;
    }

    /** The cell's residents today, null = nobody (a quiet corner, outside the basin, or a busy quarter). */
    @Nullable
    static Cel cel(int cx, int cz, long dag) {
        long h = hash(cx, cz, dag);
        double x = (cx + 0.18 + 0.64 * ((h & 0xFF) / 255.0)) * CEL, z = (cz + 0.18 + 0.64 * ((h >>> 8 & 0xFF) / 255.0)) * CEL;
        // (3 % inside the basin's edge: not right against the ring's wall)
        if (!PpPlaatsen.inBekken(x + (x - 4950) * 0.03, z + (z + 1380) * 0.03) || druk(x, z)) {
            return null;
        }
        double kans = 0.52 + 0.6 * ruis(cx / 2.6 + 40, cz / 2.6 + 40);
        if ((h >>> 16 & 0x3FF) / 1023.0 > kans) {
            return null;
        }
        if ((h >>> 26 & 0xFFFF) % BLUB_OP == 0) {
            return new Cel(cx, cz, x, z, PpSoort.BLUB, (h >>> 42 & 7) == 0 ? 2 : 1);
        }
        int n = (int) (h >>> 42 & 0xF);
        return new Cel(cx, cz, x, z, PpSoort.MUISJE, n < 6 ? 1 : n < 11 ? 2 : n < 14 ? 3 : 4);
    }

    /** In (or right beside) a quarter that has its own mice? */
    static boolean druk(double x, double z) {
        for (PpPlaatsen.Thuis t : PpPlaatsen.ALLE) {
            if (t.soort() == PpSoort.MUISJE) {
                BlockPos p = t.plek();
                double r = t.straal() + 9, dx = p.getX() - x, dz = p.getZ() - z;
                if (dx * dx + dz * dz < r * r) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The living cells round a point, nearest first. */
    static List<Cel> rond(double x, double z, double straal, long dag) {
        List<Cel> l = new ArrayList<>();
        int r = Mth.ceil(straal / CEL), ox = Mth.floor(x / CEL), oz = Mth.floor(z / CEL);
        for (int cx = ox - r; cx <= ox + r; cx++) {
            for (int cz = oz - r; cz <= oz + r; cz++) {
                Cel c = cel(cx, cz, dag);
                if (c != null && afstand2(c, x, z) < straal * straal) {
                    l.add(c);
                }
            }
        }
        l.sort(Comparator.comparingDouble(c -> afstand2(c, x, z)));
        return l;
    }

    private static double afstand2(Cel c, double x, double z) {
        return (c.x() - x) * (c.x() - x) + (c.z() - z) * (c.z() - z);
    }

    static int aantal() {
        int n = 0;
        for (PpBewoners.Groep g : PpBewoners.GROEPEN) {
            n += g.piep ? g.leden.size() : 0;
        }
        return n;
    }

    /** Soft ground where a mouse lives: grass, earth, moss; never a road. */
    static boolean zacht(Level l, double x, double y, double z) {
        BlockState s = l.getBlockState(BlockPos.containing(x, y - 0.2, z));
        return (s.is(BlockTags.DIRT) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.GRASS_BLOCK)) && !s.is(Blocks.COARSE_DIRT) && !RijdierSoort.isWeg(s);
    }

    /** Every 2 s: new cells round the players in the basin. */
    static void beheer(ServerLevel sl, List<ServerPlayer> spelers, long nu) {
        long dag = nu / 24000;
        int nieuw = 0;
        for (ServerPlayer p : spelers) {
            for (Cel c : rond(p.getX(), p.getZ(), ZIEN, dag)) {
                if (nieuw >= 8 || aantal() + c.aantal() > MAX) {
                    return;
                }
                if (PpBewoners.heeft(sl, c.sleutel()) || PpBewoners.wacht(c.sleutel(), nu)) {
                    continue;
                }
                if (maak(sl, c)) {
                    nieuw++;
                } else {
                    PpBewoners.wachtTot(c.sleutel(), nu + 400);   // (water, a house, a road: nobody here for now)
                }
            }
        }
    }

    private static boolean maak(ServerLevel sl, Cel c) {
        RandomSource r = sl.getRandom();
        for (int i = 0; i < 6; i++) {
            double x = c.x() + (i == 0 ? 0 : (r.nextDouble() - 0.5) * 12), z = c.z() + (i == 0 ? 0 : (r.nextDouble() - 0.5) * 12);
            if (!sl.isLoaded(BlockPos.containing(x, 64, z))) {
                continue;
            }
            double y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            double v = PpBewoners.vloer(sl, x, y, z, 0, 1);
            if (Double.isNaN(v) || !zacht(sl, x, v, z)) {
                continue;
            }
            return PpBewoners.maakPiep(sl, c.sleutel(), c.soort(), new Vec3(x, v, z), 8, c.aantal()) != null;
        }
        return false;
    }

    // ---- moving -----------------------------------------------------------------------------------------------------------------------------

    /** A flower (or tall grass) near a point where a mouse can sit half hidden; null when there is none in a few tries. */
    @Nullable
    private static Vec3 bloem(ServerLevel sl, Vec3 rond, RandomSource r, double straal) {
        for (int i = 0; i < 5; i++) {
            double x = Mth.floor(rond.x + (r.nextDouble() * 2 - 1) * straal) + 0.5, z = Mth.floor(rond.z + (r.nextDouble() * 2 - 1) * straal) + 0.5;
            double y = PpBewoners.vloer(sl, x, rond.y, z, 1, 2);
            if (!Double.isNaN(y)) {
                BlockState s = sl.getBlockState(BlockPos.containing(x, y + 0.1, z));
                if (s.is(BlockTags.FLOWERS) || s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS)) {
                    return new Vec3(x, y, z);
                }
            }
        }
        return null;
    }

    /** Wandering a little, peeping out from behind flowers, looking at the player. Called every {@code tikken} ticks. */
    static void beweeg(ServerLevel sl, PpBewoners.Groep g, RandomSource r, int tikken) {
        boolean nacht = PpBewoners.nacht(sl);
        ServerPlayer p = g.dichtst < 20 ? PpBewoners.dichtbij(sl, g.thuis, 24) : null;
        for (PpBewoners.Lid l : g.leden) {
            PpSoort s = l.d.soort();
            boolean muis = s.gedrag == PpSoort.Gedrag.MUIS;
            double d = p == null ? 99 : Math.sqrt(p.distanceToSqr(l.pos));
            if (muis && d < 5 && PpBewoners.snelheid(p) > 0.13 && l.toestand == 0 && !l.d.bezig()) {   // off behind a flower, away from you
                Vec3 weg = l.pos.subtract(p.position()).multiply(1, 0, 1);
                weg = weg.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : weg.normalize();
                Vec3 b = bloem(sl, l.pos.add(weg.scale(3.5)), r, 2.5);
                l.doel = b != null ? b : l.pos.add(weg.scale(3.5));
                l.toestand = 1;
                l.pauze = 0;
            }
            if (l.pauze > 0) {
                l.pauze -= tikken;
                if (d < 7 && !l.d.bezig() && r.nextInt(6) == 0 && !l.d.anim().equals(s.look.slaap())) {
                    l.d.kijk(p.position());
                }
                continue;
            }
            int uit = PpBewoners.stap(sl, l, l.doel, (l.toestand == 1 ? 0.12 : muis ? 0.07 : 0.045) * tikken, 1.02);
            l.d.zet(l.pos);
            if (uit == 0) {
                l.d.anim(s.look.loop());
                continue;
            }
            if (p != null && d < 9) {
                l.d.kijk(p.position());
            }
            boolean slaapt = nacht && r.nextInt(3) != 0;
            List<String> rust = s.look.rust();
            l.d.anim(l.toestand == 1 && muis ? "zit" : slaapt ? s.look.slaap() : rust.get(r.nextInt(rust.size())));
            l.pauze = slaapt ? 500 + r.nextInt(400) : 80 + r.nextInt(180);
            l.toestand = 0;
            Vec3 c = l.pos.distanceToSqr(g.thuis) > 64 ? g.thuis : l.pos;
            Vec3 b = muis && r.nextInt(5) < 2 ? bloem(sl, c, r, 4) : null;
            if (b != null) {
                l.doel = b;
                continue;
            }
            for (int i = 0; i < 3; i++) {   // a spot that is not on a road
                double x = c.x + (r.nextDouble() * 2 - 1) * 5, z = c.z + (r.nextDouble() * 2 - 1) * 5, y = PpBewoners.vloer(sl, x, c.y, z, 1, 2);
                if (!Double.isNaN(y) && zacht(sl, x, y, z)) {
                    l.doel = new Vec3(x, y, z);
                    break;
                }
            }
        }
    }
}
