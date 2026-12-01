package nl.juiced.guhs.feature.vadsrijk.zone9.spelen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Ding;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;

/**
 * The seven floating beds of Het Zevengeveltje (and six cushions between them, the beds are too far apart to jump): hop from one end to the
 * other; a bed you stay standing on sinks, and comes up again when you are off. There is only water below (you swim out). The things are there
 * while somebody is near, shared by everyone; a hop counts per player: from the first or the last bed to the other end with dry feet.
 */
public final class Z9Bedjes {
    public static final int BEDDEN = 7;
    /** Ticks you may stand still on one. */
    public static final int ZAK = 30;
    private static final double BIJ = 56, ZAKT = 1.5;
    static final int[] KLEUREN = {0xE05050, 0xF0A040, 0xF4E06A, 0x8CD850, 0x7CC8F0, 0xA060D0, 0xF29AC8};

    /** One thing in the water: where it floats, how deep it is now, how long somebody stands on it. */
    private static final class Drijf {
        final Vec3 waar;
        final Z9Ding.Soort soort;
        final int kleur, nr;
        Z9Ding ding;
        int staat, weg;
        double diep;

        Drijf(Vec3 waar, Z9Ding.Soort soort, int kleur, int nr) {
            this.waar = waar;
            this.soort = soort;
            this.kleur = kleur;
            this.nr = nr;
        }
    }

    private static final List<Drijf> DRIJVEN = new ArrayList<>();
    /** A hop: {the bed it began on, start tick}. */
    private static final Map<UUID, int[]> HUP = new HashMap<>();

    private Z9Bedjes() {
    }

    /** The places: bed 1, cushion, bed 2, ... bed 7 (feet height of the water's top cell + 0.75). */
    static List<Vec3> plekken() {
        List<Vec3> l = new ArrayList<>();
        for (int k = 1; k <= BEDDEN; k++) {
            Vec3 b = Z9Plek.nodig("anker_z9_07_bed_" + k).add(0, 0.75, 0);
            if (k > 1) {
                Vec3 a = l.get(l.size() - 1);
                l.add(a.lerp(b, 0.5));
            }
            l.add(b);
        }
        return l;
    }

    private static void vul() {
        if (DRIJVEN.isEmpty()) {
            List<Vec3> l = plekken();
            for (int i = 0; i < l.size(); i++) {
                boolean bed = i % 2 == 0;
                DRIJVEN.add(new Drijf(l.get(i), bed ? Z9Ding.Soort.BED : Z9Ding.Soort.KUSSEN, KLEUREN[i / 2 % KLEUREN.length], bed ? i / 2 + 1 : 0));
            }
        }
    }

    static void tick(MinecraftServer s) {
        ServerLevel sl = Vadsrijk.level(s);
        Vec3 m = Z9Plek.van("anker_z9_07_bed_4");
        if (sl == null || m == null) {
            return;
        }
        List<ServerPlayer> bij = new ArrayList<>();
        for (ServerPlayer p : sl.players()) {
            if (!p.isSpectator() && p.position().distanceToSqr(m) < BIJ * BIJ) {
                bij.add(p);
            }
        }
        tick(sl, bij);
    }

    /** (also for tests) */
    static void tick(ServerLevel sl, List<ServerPlayer> bij) {
        if (bij.isEmpty()) {
            weg();
            return;
        }
        vul();
        for (Drijf d : DRIJVEN) {
            if (d.ding == null || d.ding.isRemoved()) {
                d.diep = 0;
                d.staat = d.weg = 0;
                d.ding = Z9Ding.maak(sl, d.soort, d.kleur, d.waar, 0, null);
                if (d.ding == null) {
                    continue;
                }
                d.ding.leven = Integer.MAX_VALUE;
            }
            boolean bezet = false;
            AABB boven = d.ding.getBoundingBox().inflate(0.05, 0, 0.05).expandTowards(0, 0.35, 0);
            for (ServerPlayer p : bij) {
                if (p.getBoundingBox().intersects(boven) && p.getY() >= d.ding.getBoundingBox().maxY - 0.3) {
                    bezet = true;
                    op(p, d);
                }
            }
            if (d.weg > 0) {                            // it sank: wait, then come up
                d.weg--;
                d.diep = d.weg > 20 ? Math.min(ZAKT, d.diep + 0.12) : Math.max(0, d.diep - 0.08);
            } else if (bezet) {
                d.staat++;
                d.diep = Math.min(0.12, d.diep + 0.02);
                if (d.staat == ZAK - 10) {
                    sl.playSound(null, d.ding.blockPosition(), SoundEvents.WOOL_STEP, SoundSource.BLOCKS, 0.8f, 0.6f);
                } else if (d.staat >= ZAK) {
                    d.staat = 0;
                    d.weg = 60;
                    sl.playSound(null, d.ding.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.BLOCKS, 0.5f, 1.3f);
                }
            } else {
                d.staat = Math.max(0, d.staat - 2);
                d.diep = Math.max(0, d.diep - 0.05);
            }
            double deint = Math.sin((sl.getGameTime() + d.nr * 17) / 14.0) * 0.03;
            d.ding.zet(d.waar.add(0, deint - d.diep, 0));
        }
        HUP.entrySet().removeIf(e -> {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(e.getKey());
            if (p == null || !bij.contains(p)) {
                return true;
            }
            if (p.isInWater()) {
                Z9Taak.balk(p, "bedjes.nat");
                return true;
            }
            return sl.getServer().getTickCount() - e.getValue()[1] > 20 * 120;
        });
    }

    /** Somebody stands on one. */
    private static void op(ServerPlayer p, Drijf d) {
        if (d.nr == 0) {
            return;
        }
        boolean eind = d.nr == 1 || d.nr == BEDDEN;
        int[] h = HUP.get(p.getUUID());
        int nu = p.level().getServer().getTickCount();
        if (eind && (h == null || h[0] == d.nr)) {
            if (h == null) {
                Z9Taak.balk(p, "bedjes.start");
            }
            HUP.put(p.getUUID(), new int[] {d.nr, nu});      // (the clock runs from the last moment on the first bed)
        } else if (eind) {
            HUP.remove(p.getUUID());
            int duur = nu - h[1];
            Z9Dag.gespeeld(p, "bedjes");
            nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje.Borden.zet(p, "bedjes", duur);
            boolean best = Z9Dag.record(p, "bedjes", duur, true);
            Z9Taak.zeg(p, best ? "bedjes.best" : "bedjes.klaar", Z9Taak.tijd(duur), Z9Taak.tijd(Z9Dag.best(p, "bedjes")));
            Z9Taak.geluid(p, SoundEvents.PLAYER_LEVELUP, 0.6f, 1.4f);
        }
    }

    /** (tests) the things now in the water. */
    static List<Z9Ding> dingen() {
        List<Z9Ding> l = new ArrayList<>();
        for (Drijf d : DRIJVEN) {
            if (d.ding != null && !d.ding.isRemoved()) {
                l.add(d.ding);
            }
        }
        return l;
    }

    static void weg() {
        for (Drijf d : DRIJVEN) {
            if (d.ding != null) {
                d.ding.discard();
            }
        }
        DRIJVEN.clear();
        HUP.clear();
    }
}
