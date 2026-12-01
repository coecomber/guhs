package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.pension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.SpelPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** Z8-SPELEN, the dragon inn: the guest of the day, every chore by a robot, nobody gets stuck. Run: {@code -Pgt=Z8Pension}. */
public class Z8PensionGameTests {
    private static final String B = "z8_spelen_pension";

    @GuhTest(template = "empty", batch = B)
    public static void gasten(GameTestHelper helper) {
        Language taal = Language.getInstance();
        Set<Integer> acht = new HashSet<>();
        LocalDate d = LocalDate.of(2026, 12, 1);
        for (int i = 0; i < 8; i++) {
            acht.add(GastenBoek.vanDag(d.plusDays(i)));
        }
        helper.assertTrue(acht.size() == 8, "all eight in eight days");
        List<String> fout = new ArrayList<>();
        for (GastenBoek.Gast g : GastenBoek.GASTEN) {
            for (String s : List.of("gast.", "rook.", "dank.", "thuis.", "aai.")) {
                if (!taal.has(Pension.P + s + g.id())) {
                    fout.add(s + g.id());
                }
            }
        }
        for (PensionPotje.Klus k : PensionPotje.Klus.values()) {
            for (String s : List.of("klus.", "hud.", "gelukt.", "mislukt.")) {
                if (!taal.has(Pension.P + s + k.name().toLowerCase())) {
                    fout.add(s + k);
                }
            }
        }
        for (int i = 0; i < PensionPotje.ZINNEN; i++) {
            for (String s : List.of(".vraag", ".0", ".1", ".2")) {
                if (!taal.has(Pension.P + "verhaal." + i + s)) {
                    fout.add("verhaal " + i + s);
                }
            }
        }
        GastenBoek.ETEN.forEach(e -> {
            if (!taal.has(Pension.P + "eten." + e)) {
                fout.add("eten " + e);
            }
        });
        helper.assertTrue(fout.isEmpty(), "texts: " + fout);
        // three different chores, and all six turn up
        EnumSet<PensionPotje.Klus> alle = EnumSet.noneOf(PensionPotje.Klus.class);
        for (long s = 0; s < 60; s++) {
            PensionPotje w = new PensionPotje(Z8SpelKern.soort("pension"), helper.getLevel(), s * 7919, 0);
            helper.assertTrue(w.klussen.size() == 3 && new HashSet<>(w.klussen).size() == 3, "three different ones");
            alle.addAll(w.klussen);
        }
        helper.assertTrue(alle.size() == 6, "all six");
        helper.succeed();
    }

    private static ServerPlayer speler(GameTestHelper helper, Vec3 m) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        for (String k : List.copyOf(Lintjes.tag(p).keySet())) {
            Lintjes.tag(p).remove(k);
        }
        p.snapTo(m.x, m.y, m.z + 10);
        return p;
    }

    private static Vec3 plek(GameTestHelper helper, boolean laad) {
        BlockPos o = helper.absolutePos(BlockPos.ZERO);
        Vec3 m = new Vec3(o.getX() + 3200.5, 150, o.getZ() + 3000.5);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 4; z++) {
                helper.getLevel().setChunkForced(((int) m.x >> 4) + x, ((int) m.z >> 4) + z, laad);
                if (laad) {
                    helper.getLevel().getChunk(((int) m.x >> 4) + x, ((int) m.z >> 4) + z);
                }
            }
        }
        return m;
    }

    /** Every spot of the inn round m (the real world knows them too: one left out stays thousands of blocks away). */
    private static void zetPlekken(Vec3 m) {
        SpelPlekken.test("z8_pension", m.add(0, 0, 8));
        SpelPlekken.test("z8_pension_erf", m.add(2, 0, 18));
        SpelPlekken.test("z8_schubje", m.add(0, 0, -3));
        int[][] s = {{-23, 33}, {-2, 34}, {23, 35}, {25, 8}};
        for (int k = 0; k < s.length; k++) {
            SpelPlekken.test("z8_snuffel_" + (k + 1), m.add(s[k][0], 0, s[k][1]));
        }
    }

    /** The real spots: well inside the field of the game and on one level. */
    @GuhTest(template = "empty", batch = B)
    public static void echtePlekken(GameTestHelper helper) {
        Vec3 m = Z8SpelKern.soort("pension").midden().get();
        List<Vec3> l = new ArrayList<>(List.of(Pension.plek("z8_pension_erf", 2, 0, 18), Z8SpelKern.soort("pension").veilig().get()));
        for (int k = 0; k < 4; k++) {
            l.add(Pension.snuffel(k));
        }
        for (Vec3 v : l) {
            helper.assertTrue(v.subtract(m).horizontalDistance() < Z8SpelKern.soort("pension").straal() - 12 && Math.abs(v.y - m.y) < 3, "spot " + v + " / " + m);
        }
        helper.succeed();
    }

    /** One tick of the robot on the chore of now. */
    private static void robot(PensionPotje w, Deelnemer d, ServerPlayer p) {
        if (w.nu < 0 || w.nu >= w.klussen.size() || w.pauze > 0) {
            return;
        }
        switch (w.klus()) {
            case ETEN -> {
                if (w.tijd % 30 == 20) {
                    w.antwoord(p, w.opties.indexOf(w.gast().lekker()));
                }
            }
            case VERHAALTJE -> {
                if (w.tijd % 30 == 20) {
                    for (int k = 0; k < 3; k++) {
                        if (w.volgorde(k) == 2) {
                            w.antwoord(p, k);
                            break;
                        }
                    }
                }
            }
            case POETSEN -> {
                if (w.tijd % 15 == 0) {
                    w.vlekVoorTest(d, p);
                }
            }
            case MARSHMALLOW -> {
                if (w.tijd % 60 == 59) {
                    w.losgelaten(d, p, Z8SpelenRegistry.STOK.get(), 50);
                }
            }
            case BOERTJE -> {
                if (w.ritme != null && w.ritme.beat() >= 0) {
                    w.klik(d, p, 0);
                }
            }
            case UITLATEN -> {
                Vec3 doel = Pension.snuffel(Math.min(3, w.stap)), r = doel.subtract(p.position());
                if (r.length() > 1) {
                    Vec3 n = p.position().add(r.normalize().scale(Math.min(0.22, r.length())));
                    p.snapTo(n.x, n.y, n.z);
                }
            }
        }
    }

    /** Every chore can be done well: rounds until all six were seen, each with three stars; ribbons only for the first of the day. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void klusjes(GameTestHelper helper) {
        Vec3 m = plek(helper, true);
        zetPlekken(m);
        EnumSet<PensionPotje.Klus> gedaan = EnumSet.noneOf(PensionPotje.Klus.class);
        List<String> fout = new ArrayList<>();
        int[] meld = {0};
        ServerPlayer p = speler(helper, m);
        NpcApi.MeldHaak h = (x, soort, waarde) -> meld[0] += x == p && (soort + ":" + waarde).equals("z8spel:pension:gast") ? 1 : 0;
        NpcApi.MELD.add(h);
        try {
            int rondes = 0, vandaag = GastenBoek.vandaag();
            while (gedaan.size() < 6 && rondes < 12) {
                p.snapTo(m.x, m.y, m.z + 12);
                helper.assertTrue(Pension.begin(p, vandaag, false), "starts");
                PensionPotje w = (PensionPotje) Z8SpelKern.potje(p);
                Deelnemer d = w.deelnemer(p);
                w.meteen();
                gedaan.addAll(w.klussen);
                for (int t = 0; t < 8000 && Z8SpelKern.bezig(p); t++) {
                    w.stapVoorTest();
                    robot(w, d, p);
                }
                if (Z8SpelKern.bezig(p) || d.score != 3 || w.goed != 3) {
                    fout.add("round " + rondes + " " + w.klussen + ": " + w.goed + "/" + d.score + " at " + w.nu + " stap " + w.stap + " raak " + w.raak);
                    Z8SpelKern.stop(p, nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden.ZELF);
                }
                if (w.dingen() != 0 || LeenItem.heeft(p, Z8SpelenRegistry.STOK.get())) {
                    fout.add("things left");
                }
                rondes++;
            }
            helper.assertTrue(fout.isEmpty(), String.join("; ", fout));
            helper.assertTrue(gedaan.size() == 6, "all six chores: " + gedaan);
            helper.assertTrue(Lintjes.aantal(p) == 11, "ribbons for one round a day: " + Lintjes.aantal(p));
            helper.assertTrue(meld[0] == rondes && GastenBoek.sterren(p, vandaag) == 3 && GastenBoek.eersteGast(p) && !GastenBoek.alleGasten(p), "guest book and meld");
            // another guest: one star less
            p.snapTo(m.x, m.y, m.z + 12);
            int ander = (vandaag + 1) % 8;
            Pension.begin(p, ander, false);
            PensionPotje w = (PensionPotje) Z8SpelKern.potje(p);
            Deelnemer d = w.deelnemer(p);
            w.meteen();
            for (int t = 0; t < 8000 && Z8SpelKern.bezig(p); t++) {
                w.stapVoorTest();
                robot(w, d, p);
            }
            helper.assertTrue(GastenBoek.sterren(p, ander) == 2 && Lintjes.aantal(p) == 11, "another guest: " + GastenBoek.sterren(p, ander));
            // the guest book is per account: it does not hang on the character's own data
            for (String k : List.copyOf(Lintjes.tag(p).keySet())) {
                Lintjes.tag(p).remove(k);
            }
            helper.assertTrue(GastenBoek.aantal(p) == 2, "stays over a character switch");
        } finally {
            NpcApi.MELD.remove(h);
            SpelPlekken.testWeg();
            plek(helper, false);
        }
        helper.succeed();
    }

    /** Doing nothing: the round ends by itself, nothing is stuck, no ribbons. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 600)
    public static void nietsDoen(GameTestHelper helper) {
        Vec3 m = plek(helper, true);
        zetPlekken(m);
        try {
            ServerPlayer p = speler(helper, m);
            p.snapTo(m.x, m.y, m.z + 12);
            Pension.begin(p, 0, false);
            PensionPotje w = (PensionPotje) Z8SpelKern.potje(p);
            w.meteen();
            int t = 0;
            for (; t < w.duur() + 10 && Z8SpelKern.bezig(p); t++) {
                w.stapVoorTest();
            }
            helper.assertTrue(t > 400 && !Z8SpelKern.bezig(p) && Lintjes.aantal(p) == 0 && w.dingen() == 0, "over by itself after " + t);
        } finally {
            SpelPlekken.testWeg();
            plek(helper, false);
        }
        helper.succeed();
    }
}
