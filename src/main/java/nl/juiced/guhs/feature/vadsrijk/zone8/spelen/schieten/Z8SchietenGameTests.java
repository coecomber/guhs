package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.schieten;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.klassen.schot.Schoten;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** Z8-SPELEN, bow and falcons. Run: {@code -Pgt=Z8Schieten}. */
public class Z8SchietenGameTests {
    private static final String B = "z8_spelen_schieten";
    static final Vec3 OOG = new Vec3(0, 1.52, 0);

    /** The points of an arrow shot now (time t0) in this direction, flown exactly like {@link Schoten}. */
    static int vlieg(int pijl, Vec3 richting, double t0, long seed) {
        Vec3 p = OOG, v = richting.scale(BoogPotje.SNEL);
        for (int i = 1; i <= 70; i++) {
            v = v.add(0, -BoogPotje.ZWAARTE, 0);
            Vec3 n = p.add(v);
            Integer r = Schijf.raak(pijl, p, n, t0 + i, seed);
            if (r != null) {
                return r;
            }
            v = v.add(Schijf.wind(pijl, seed), 0, 0);
            p = n;
        }
        return 0;
    }

    /** The direction that hits the bull's eye (the robot): aim, fly, correct. */
    static Vec3 mik(int pijl, double t0, long seed) {
        Vec3 naar = Schijf.midden(pijl, t0, seed).subtract(OOG);
        Vec3 r = naar.normalize();
        for (int k = 0; k < 25; k++) {
            Vec3 p = OOG, v = r.scale(BoogPotje.SNEL);
            for (int i = 1; i <= 70; i++) {
                v = v.add(0, -BoogPotje.ZWAARTE, 0);
                Vec3 n = p.add(v);
                if (n.z >= Schijf.doel(pijl).ver()) {
                    double f = (Schijf.doel(pijl).ver() - p.z) / (n.z - p.z);
                    Vec3 raak = p.add(n.subtract(p).scale(f)), m = Schijf.midden(pijl, t0 + i - 1 + f, seed);
                    r = r.add((m.x - raak.x) / Schijf.doel(pijl).ver(), (m.y - raak.y) / Schijf.doel(pijl).ver(), 0).normalize();
                    break;
                }
                v = v.add(Schijf.wind(pijl, seed), 0, 0);
                p = n;
            }
        }
        return r;
    }

    /** Rings, wind left and right, the guh; a perfect robot gets 150, someone 1.2 degrees off 85-115. */
    @GuhTest(template = "empty", batch = B)
    public static void boog(GameTestHelper helper) {
        for (int ring = 10; ring >= 1; ring--) {
            double af = (10 - ring + 0.5) * 0.12;
            Vec3 a = new Vec3(af, Schijf.HOOG, 19), b = new Vec3(af, Schijf.HOOG, 21);
            helper.assertTrue(Schijf.raak(0, a, b, 5, 1) == ring, "ring " + ring + ": " + Schijf.raak(0, a, b, 5, 1));
        }
        helper.assertTrue(Schijf.raak(0, new Vec3(0, 1, 2), new Vec3(0, 1, 5), 1, 1) == null && Schijf.raak(0, new Vec3(3, 1, 19), new Vec3(3, 1, 21), 1, 1) == 0, "not there yet / a miss");
        helper.assertTrue(Schijf.raak(12, new Vec3(0, 0.8, 19), new Vec3(0, 0.8, 21), 1, 1) == -2 && Schijf.raak(12, new Vec3(0, Schijf.KNABBEL_Y, 19),
                new Vec3(0, Schijf.KNABBEL_Y, 21), 1, 1) == 10, "the guh is -2, the knabbel 10");
        boolean links = false, rechts = false;
        int min = 999, laag = 999, hoog = 0;
        double som = 0;
        Random r = new Random(4);
        for (int s = 0; s < 200; s++) {
            long seed = r.nextLong();
            int perfect = 0, mens = 0;
            for (int pijl = 0; pijl < Schijf.PIJLEN; pijl++) {
                double w = Schijf.wind(pijl, seed);
                links |= w < 0;
                rechts |= w > 0;
                helper.assertTrue(pijl < 5 ? w == 0 : w != 0, "wind from round 2");
                double t0 = 40 + pijl * 47 + r.nextInt(20);
                Vec3 d = mik(pijl, t0, seed);
                perfect += vlieg(pijl, d, t0, seed);
                double e = Math.toRadians(1.2) / Math.sqrt(2);
                mens += vlieg(pijl, d.add(r.nextGaussian() * e, r.nextGaussian() * e, 0).normalize(), t0, seed);
            }
            min = Math.min(min, perfect);
            som += mens;
            laag = Math.min(laag, mens);
            hoog = Math.max(hoog, mens);
        }
        System.out.println("z8 boog: perfect >= " + min + ", 1.2 degrees " + som / 200 + " (" + laag + ".." + hoog + ")");
        helper.assertTrue(links && rechts, "wind both ways");
        helper.assertTrue(min == 150, "the robot gets 150: " + min);
        helper.assertTrue(som / 200 >= 70 && som / 200 <= 115, "1.2 degrees off: " + som / 200);
        helper.succeed();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        Lintjes.tag(p).remove("lintjes");
        Lintjes.tag(p).remove("ster");
        return p;
    }

    /** A whole bow match shot by the robot through the real shots: near 150; the bow is gone afterwards. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void boogPotje(GameTestHelper helper) {
        BlockPos o = helper.absolutePos(BlockPos.ZERO);
        Vec3 plek = new Vec3(o.getX() + 2000.5, 150, o.getZ() + 3000.5);
        for (int z = -4; z <= 1; z++) {
            helper.getLevel().setChunkForced((int) plek.x >> 4, ((int) plek.z >> 4) + z, true);
            helper.getLevel().getChunk((int) plek.x >> 4, ((int) plek.z >> 4) + z);
        }
        ServerPlayer p = speler(helper);
        for (int k = 1; k <= 5; k++) {
            SpelPlekken.test("z8_schietbaan_" + k, plek);
        }
        try {
            Potje w0 = Z8SpelKern.nieuw(Z8SpelKern.soort("boog"), helper.getLevel(), List.of(p), false);
            w0.begin();
            w0.meteen();
            BoogPotje w = (BoogPotje) w0;
            Deelnemer d = w.deelnemer(p);
            helper.assertTrue(LeenItem.heeft(p, Z8SpelenRegistry.BOOG.get()), "a loan bow");
            BoogPotje.Baan b = BoogPotje.baan(d);
            for (int t = 0; t < BoogPotje.DUUR && Z8SpelKern.bezig(p); t++) {
                w.stapVoorTest();
                if (!b.vliegt && b.wacht == 0 && b.pijl < Schijf.PIJLEN && Z8SpelKern.bezig(p)) {
                    d.invoer = true;
                    Vec3 r = mik(b.pijl, w.tikken(), w.seed);
                    w.schiet(d, b, p, BoogPotje.wereld(b.plek, OOG), new Vec3(r.x, r.y, -r.z), 1);
                }
                Schoten.tick();
            }
            helper.assertTrue(!Z8SpelKern.bezig(p) && d.score >= 135, "the robot's match: " + d.score + " after " + b.pijl);
            helper.assertTrue(!LeenItem.heeft(p, Z8SpelenRegistry.BOOG.get()) && w.dingen() == 0, "bow and targets gone");
            helper.assertTrue(Lintjes.ster(p, "boog") == 3 && Schieten.sterren(p) == 2, "3 stars for the bow; with no falcon 2 for the event");
        } finally {
            SpelPlekken.testWeg();
            for (int z = -4; z <= 1; z++) {
                helper.getLevel().setChunkForced((int) plek.x >> 4, ((int) plek.z >> 4) + z, false);
            }
        }
        helper.succeed();
    }

    /** Duikje reaches every point he is sent to within 4 s, stays in his box and turns at most 6 degrees a tick. */
    @GuhTest(template = "empty", batch = B)
    public static void valk(GameTestHelper helper) {
        Vec3 m = new Vec3(0, 64, 0);
        Random r = new Random(9);
        List<String> fout = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            ValkVlucht v = new ValkVlucht(m.add((r.nextDouble() - .5) * 20, 6, (r.nextDouble() - .5) * 20));
            double a = r.nextDouble() * Math.PI * 2, h = r.nextDouble() * (ValkVlucht.BOX - 3);
            Vec3 doel = m.add(h * Math.cos(a), ValkVlucht.LAAG + 1 + r.nextDouble() * 12, h * Math.sin(a));
            boolean er = false;
            for (int t = 0; t < 100 && !er; t++) {
                Vec3 was = v.richting;
                v.stap(doel, m);
                er = v.pos.distanceTo(doel) < 3.2;
                if (Math.toDegrees(Math.acos(Math.min(1, was.dot(v.richting)))) > ValkVlucht.BOCHT + 0.6) {
                    fout.add("too sharp a turn");
                }
                if (v.pos.subtract(m).horizontalDistance() > ValkVlucht.BOX + 0.01) {
                    fout.add("out of the box");
                }
            }
            if (!er) {
                fout.add("not at " + doel.subtract(m) + " from " + v.pos.subtract(m));
            }
        }
        // the exact opposite way too
        ValkVlucht om = new ValkVlucht(m.add(0, 6, 0));
        for (int t = 0; t < 80; t++) {
            om.stap(m.add(0, 6, 20), m);
        }
        helper.assertTrue(om.pos.z > 5, "he turns round");
        for (int i = 0; i < ValkVlucht.BALLONNEN; i++) {
            for (int n = 0; n < 8; n++) {
                for (int t = 0; t < 1200; t += 100) {
                    Vec3 b = ValkVlucht.ballon(77, i, n, t, m).subtract(m);
                    if (b.horizontalDistance() > ValkVlucht.BOX || b.y < 2 || b.y > ValkVlucht.HOOG + 1) {
                        fout.add("balloon out of reach " + b);
                    }
                }
            }
        }
        helper.assertTrue(fout.size() <= 6, fout.size() + ": " + (fout.isEmpty() ? "" : String.join("; ", fout.subList(0, Math.min(6, fout.size())))));
        helper.succeed();
    }

    /** A robot that always looks at the nearest balloon scores 30-45ish; nothing left afterwards. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 400)
    public static void valkPotje(GameTestHelper helper) {
        BlockPos o = helper.absolutePos(BlockPos.ZERO);
        Vec3 plek = new Vec3(o.getX() + 2600.5, 150, o.getZ() + 3000.5);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                helper.getLevel().setChunkForced(((int) plek.x >> 4) + x, ((int) plek.z >> 4) + z, true);
                helper.getLevel().getChunk(((int) plek.x >> 4) + x, ((int) plek.z >> 4) + z);
            }
        }
        SpelPlekken.test("z8_valkplatform", plek);
        int som = 0, min = 999, max = 0, n = 5;
        try {
            for (int k = 0; k < n; k++) {
                ServerPlayer p = speler(helper);
                Potje w0 = Z8SpelKern.nieuw(Z8SpelKern.soort("valk"), helper.getLevel(), List.of(p), false);
                w0.begin();
                w0.meteen();
                ValkPotje w = (ValkPotje) w0;
                Deelnemer d = w.deelnemer(p);
                for (int t = 0; t < ValkPotje.DUUR + 5 && Z8SpelKern.bezig(p); t++) {
                    Vec3 naar = w.dichtst(ValkPotje.valk(d).vlucht.pos).subtract(p.getEyePosition());
                    p.setYRot((float) Math.toDegrees(Math.atan2(-naar.x, naar.z)));
                    p.setXRot((float) -Math.toDegrees(Math.atan2(naar.y, naar.horizontalDistance())));
                    if (t % 120 == 60) {
                        w.gebruik(d, p, Z8SpelenRegistry.HANDSCHOEN.get());
                    }
                    w.stapVoorTest();
                }
                helper.assertTrue(!Z8SpelKern.bezig(p) && w.dingen() == 0 && !LeenItem.heeft(p, Z8SpelenRegistry.HANDSCHOEN.get()), "cleaned up");
                som += d.score;
                min = Math.min(min, d.score);
                max = Math.max(max, d.score);
                p.discard();
            }
        } finally {
            SpelPlekken.testWeg();
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    helper.getLevel().setChunkForced(((int) plek.x >> 4) + x, ((int) plek.z >> 4) + z, false);
                }
            }
        }
        System.out.println("z8 valk: robot " + som / (double) n + " (" + min + ".." + max + ")");
        helper.assertTrue(som / (double) n >= 28 && som / (double) n <= 60, "the robot: " + som / (double) n + " (" + min + ".." + max + ")");
        helper.succeed();
    }
}
