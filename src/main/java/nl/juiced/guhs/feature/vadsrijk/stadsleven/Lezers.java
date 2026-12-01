package nl.juiced.guhs.feature.vadsrijk.stadsleven;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.entity.GuhClothes;
import nl.juiced.guhs.feature.emotes.Emote;
import nl.juiced.guhs.feature.vadsrijk.zone9.leven.Z9LevenRegistry;

/**
 * Z9-leven: the town life only De Boekenlegger has: {@link Voorlees}: somebody reads a story aloud, a few guhs sit round and listen (by
 * night with more yawns: "nog een hoofdstuk"). Every story stops just before its end; the listeners have an opinion about that.
 * Like every town scene: never saved, only near a player, within the caps of {@link StadsLeven}.
 */
final class Lezers {
    /** Lines of the click pools, stories and lines per story. */
    static final int LEZER = 5, LUISTER = 8, VERHALEN = 6, ZINNEN = 4;
    static final String STAD = "z9_boekenlegger";

    private Lezers() {
    }

    static MutableComponent regel(String pool, int n, RandomSource r) {
        return Component.translatable(Z9LevenRegistry.L + pool + "." + r.nextInt(n));
    }

    /** The readers of De Boekenlegger. */
    static void kleed(LevenGuh g, RandomSource r) {
        switch (r.nextInt(5)) {
            case 0, 1 -> g.wear(GuhClothes.BIEB_LEESBRIL);
            case 2 -> g.wear(GuhClothes.THEEMUTSJE);
            case 3 -> g.wear(GuhClothes.TUINHOEDJE);
            default -> {
            }
        }
    }

    static final class Voorlees extends Groep {
        final LevenGuh lezer;
        final List<LevenGuh> luister = new ArrayList<>();
        final Vec3 m;
        int verhaal, zin, wacht = 60, blij;

        private Voorlees(Steden.Stad stad, LevenGuh lezer, Vec3 m, int verhaal) {
            super(StadsLeven.nieuweSleutel("voorlees"), Soort.VOORLEES, stad);
            this.lezer = lid(lezer);
            this.m = m;
            this.verhaal = verhaal;
        }

        @Nullable
        static Voorlees maak(ServerLevel sl, Steden.Stad stad, Vec3 bij, RandomSource r, StadsLeven.Niveau n) {
            if (!stad.id().equals(STAD) || StadsLeven.regen(sl)) {
                return null;
            }
            for (Plekken.Plek p : Plekken.rond(sl, bij, 8, Soort.VOORLEES.zicht - 8, Plekken.Soort.GROND, r)) {
                Vec3 m = p.midden();
                if (Steden.op(m) != stad || !StadsLeven.vrij(m, 4.5) || !Straat.Muzikant.open(sl, p.pos(), 2)) {
                    continue;
                }
                float yaw = r.nextInt(4) * 90;
                LevenGuh lezer = StadsLeven.maakGuh(sl, m, yaw, r, false, stad);
                if (lezer == null) {
                    return null;
                }
                lezer.wear(GuhClothes.BIEB_LEESBRIL);
                Voorlees v = new Voorlees(stad, lezer, m, r.nextInt(VERHALEN));
                double voor = Math.toRadians(yaw + 90);
                int wil = n == StadsLeven.Niveau.VOL ? 3 + r.nextInt(2) : 2;
                for (int i = 0; i < wil; i++) {
                    double a = voor + (i - (wil - 1) / 2.0) * 0.75;
                    Vec3 z = m.add(Math.cos(a) * 1.9, 0, Math.sin(a) * 1.9);
                    double y = Plekken.grondY(sl, z.x, m.y, z.z);
                    if (Double.isNaN(y) || Math.abs(y - m.y) > 0.6) {
                        continue;
                    }
                    float naar = (float) Math.toDegrees(Math.atan2(-(m.x - z.x), m.z - z.z));
                    LevenGuh g = StadsLeven.maakGuh(sl, new Vec3(z.x, y, z.z), naar, r, r.nextInt(3) > 0, stad);
                    if (g == null) {
                        continue;
                    }
                    g.zit(true);
                    g.kijk(naar);
                    v.luister.add(v.lid(g));
                }
                if (v.luister.size() < 2) {
                    v.weg();
                    continue;
                }
                v.duur = 20 * (180 + r.nextInt(180));
                return v;
            }
            return null;
        }

        @Override
        Vec3 midden() {
            return m;
        }

        @Override
        String klikRegel(LevenGuh g) {
            return g == lezer ? "lezer" : "luister";
        }

        @Override
        boolean tick(ServerLevel sl) {
            t++;
            RandomSource r = sl.getRandom();
            if ((duur > 0 && t > duur || StadsLeven.regen(sl)) && !Babbels.iemandHoort(sl, m)) {
                return false;
            }
            if (blij > 0 && --blij == 0) {
                luister.forEach(g -> g.houd(null));
            }
            if (--wacht > 0) {
                return true;
            }
            if (!Babbels.iemandHoort(sl, m) || StadsLeven.bubbelsIn(stad) >= Babbels.MAX_TEGELIJK) {
                wacht = 40;   // (nobody listens: the story waits)
                return true;
            }
            if (zin < ZINNEN) {
                lezer.zeg(Babbels.bubbel(Component.translatable(Z9LevenRegistry.L + "verhaal." + verhaal + "." + zin)), 84);
                if (zin > 0) {
                    sl.playSound(null, m.x, m.y + 0.6, m.z, Beestjes.geluid("vr.z9leven.blad"), SoundSource.NEUTRAL, 0.3f, 1.1f + r.nextFloat() * 0.1f);
                }
                zin++;
                wacht = 96;
                if (zin == 2 && r.nextBoolean()) {
                    luister.get(r.nextInt(luister.size())).houd(StadsLeven.nacht(sl) ? Emote.GAPEN : Emote.RECHTOP);
                    blij = 60;
                }
                return true;
            }
            // the end is missing: somebody says so, then another story
            luister.get(r.nextInt(luister.size())).zeg(Babbels.bubbel(regel("luister", LUISTER, r)), 80);
            for (LevenGuh g : luister) {
                g.houd(StadsLeven.nacht(sl) && r.nextBoolean() ? Emote.GAPEN : r.nextBoolean() ? Emote.HARTJES : null);
            }
            blij = 60;
            zin = 0;
            verhaal = (verhaal + 1 + r.nextInt(VERHALEN - 1)) % VERHALEN;
            wacht = 220 + r.nextInt(160);
            return true;
        }
    }
}
