package nl.juiced.guhs.feature.vadsrijk.zone8.beweging;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;
import nl.juiced.guhs.feature.verhaal.Cutscene;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Z8-BEWEGING: (1) the tracks and the ballet are sound, every text is there; (2) per trip: on, along, off at its end, and the four ways
 * it can be cut off (sneaking, logging out, the seat gone, a crash) never leave anybody in the air; (3) the puzzles can be solved by two
 * players at once, mistakes never lock; (4) every scene ends exactly once with its meld, whatever happens; (5) the films run out on
 * the server. Run: {@code runGameTestServer -Pgt=Z8BewegingGameTests,Z8Contract}.
 */
public class Z8BewegingGameTests {
    private static final String B = "z8_beweging";

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        p.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        Spelers.data(p).extra.remove(BewegingData.SLICE);
        Z8Banen.test = true;
        return p;
    }

    private static void weg(GameTestHelper helper, ServerPlayer p) {
        Z8Puzzels.vergeet(p);
        Z8Scenes.uitgelogd(p);
        Praat.vergeet(p);
        p.stopRiding();
        helper.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
    }

    @GuhTest(template = "empty", batch = B)
    public static void banenEnTeksten(GameTestHelper helper) {
        Language t = Language.getInstance();
        helper.assertTrue(QuestMotor.ACTIES.containsKey(Z8Ids.ACTIE_BAAN) && QuestMotor.ACTIES.containsKey(Z8Ids.ACTIE_SCENE), "actions registered");
        for (String id : List.of("vliegbaan_1", "vliegbaan_2", "vliegbaan_3", "lange_baan", "zwaan_rond", "tuin_1", "tuin_2", "tuin_3", "tuin_4")) {
            Banen.Rit r = Banen.van(id);
            helper.assertTrue(r != null && r.lengte() > 20, "trip " + id);
            helper.assertTrue(t.has(Z8Banen.K + "start." + id), "text of " + id);
            helper.assertTrue(Banen.plek(r.baan().uit) != null, "end spot of " + id);
            Vec3 eind = r.baan().op(r.tot()).add(0, -r.hang(), 0);
            BlockPos uit = Z8Banen.eind(r);
            helper.assertTrue(Math.hypot(eind.x - uit.getX() - 0.5, eind.z - uit.getZ() - 0.5) < 16, "the track of " + id + " ends near where you get off: " + eind + " " + uit);
            float duur = Banen.duur(r.lengte(), r.snel());
            helper.assertTrue(duur > 3 && duur < 200, id + " takes " + duur + " s");
            Vec3 vorig = r.baan().op(r.van());
            for (double s = r.van(); s <= r.tot(); s += 1) {
                Vec3 q = r.baan().op(s);
                helper.assertTrue(q.distanceTo(vorig) < 1.6, id + " jumps at " + s);
                vorig = q;
            }
            double w = 0;
            for (float s = 0; s <= duur + 1; s += 0.25f) {
                double d = Banen.afstand(r.lengte(), r.snel(), s);
                helper.assertTrue(d >= w - 1e-6 && d - w <= r.snel() * 0.25 + 0.05, id + " is smooth");
                w = d;
            }
            helper.assertTrue(Math.abs(w - r.lengte()) < 0.01, id + " arrives");
        }
        // the Lange Baan comes down at the field's rim, and only opens when the weights hang
        Banen.Rit lang = Banen.van("lange_baan");
        BlockPos eind = Z8WereldPlekken.plek("z8_lange_baan_eind");
        helper.assertTrue(lang.baan().op(lang.tot()).distanceTo(Vec3.atBottomCenterOf(eind)) < 8, "the Lange Baan ends at z8_lange_baan_eind");
        // the ballet: twelve swans, never near each other; a swan that leaves now has room
        Banen.Baan z = Banen.ALLE.get("rondvaart");
        for (int i = 0; i < Banen.ZWANEN; i++) {
            double d = Math.abs(Banen.zwaan(i, 777) - Banen.zwaan((i + 1) % Banen.ZWANEN, 777));
            d = Math.min(d, z.lengte() - d);
            helper.assertTrue(d > 60, "swans " + i + " and the next: " + d);
        }
        for (Banen.Rit r : Banen.RITTEN) {
            if (r.baan() == z) {
                for (long nu = 0; nu < 400; nu += 7) {
                    int wacht = Banen.wachttijd(r.van(), nu);
                    helper.assertTrue(wacht >= 0 && wacht < 160, "wait " + wacht);
                    for (int i = 0; i < Banen.ZWANEN; i++) {
                        double d = Math.abs(Banen.zwaan(i, nu + wacht) - r.van());
                        d = Math.min(d, z.lengte() - d);
                        helper.assertTrue(d > Banen.RUIMTE_VOOR - 1.5, "room at the start: " + d);
                    }
                }
            }
        }
        for (Toestellen.Toestel x : Toestellen.ALLE.values()) {
            helper.assertTrue(Banen.plek(x.plek()) != null, "spot of " + x.id());
            helper.assertTrue(x.rit().isEmpty() || Banen.van(x.rit()) != null, "trip of " + x.id());
        }
        for (String s : List.of("vr_z8_baanzitje", "vr_z8_toestel")) {
            helper.assertTrue(t.has("entity.guhs." + s), "name " + s);
        }
        helper.assertTrue(Z8BewegingRegistry.ZITJE.get().canSerialize(), "riding needs a serializable type");
        helper.succeed();
    }

    /** On, along, off; sneaking; logging out; the seat gone; a crash. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void ritten(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Vec3 thuis = p.position();
        helper.assertTrue(Z8Banen.start(p, "lange_baan") == null && !p.isPassenger(), "the Lange Baan is shut before its weights hang");
        helper.assertTrue(Z8Banen.start(p, "bestaat_niet") == null, "an unknown trip does nothing");
        BewegingData.zetOpgelost(p, "hert");
        for (Banen.Rit r : Banen.RITTEN) {
            BlockPos uit = Z8Banen.eind(r);
            // on, along, off
            p.snapTo(thuis.x, thuis.y, thuis.z);
            BaanZitje z = Z8Banen.start(p, r.id());
            helper.assertTrue(z != null && p.getVehicle() == z, r.id() + ": on");
            helper.assertTrue(r.id().equals(BewegingData.tekst(p, "rit")), r.id() + ": remembered");
            helper.assertTrue(Z8Banen.start(p, r.id()) == null, r.id() + ": not twice");
            p.setShiftKeyDown(true);
            boolean zwaan = r.baan().soort == Banen.Soort.ZWAAN;
            helper.assertTrue(Z8Banen.magUitstappen(p, z) == zwaan, r.id() + ": sneaking off only from a swan");
            p.setShiftKeyDown(false);
            z.zetRit(r, r.van(), helper.getLevel().getGameTime() - (long) (z.duur() * 10));
            z.tick();
            helper.assertTrue(p.getVehicle() == z && z.rijdt(), r.id() + ": halfway");
            helper.assertTrue(z.position().distanceTo(z.plek(0)) < 0.01, r.id() + ": on its track");
            z.zetRit(r, r.van(), helper.getLevel().getGameTime() - (long) (z.duur() * 20) - 40);
            z.tick();
            geland(helper, p, r, uit, "arrived");
            helper.assertTrue(z.isRemoved(), r.id() + ": the seat is gone");
            // logging out halfway
            p.snapTo(thuis.x, thuis.y, thuis.z);
            z = Z8Banen.start(p, r.id());
            z.zetRit(r, r.van(), helper.getLevel().getGameTime() - (long) (z.duur() * 10));
            z.tick();
            Z8Banen.uitgelogd(p);
            geland(helper, p, r, uit, "logged out");
            // the seat disappears halfway (also: sneaking off a swan)
            p.snapTo(thuis.x, thuis.y, thuis.z);
            z = Z8Banen.start(p, r.id());
            z.zetRit(r, r.van(), helper.getLevel().getGameTime() - (long) (z.duur() * 10));
            z.tick();
            Vec3 lucht = z.position();
            z.uit = true;
            p.stopRiding();
            z.discard();
            p.snapTo(lucht.x, lucht.y, lucht.z);
            Z8Banen.tik(p);
            geland(helper, p, r, uit, "seat gone");
            // a crash: saved in the air, the next login puts them down
            BewegingData.zet(p, "rit", r.id());
            p.snapTo(lucht.x, lucht.y, lucht.z);
            Z8Banen.ingelogd(p);
            geland(helper, p, r, uit, "crash");
            // teleported away: they stay where they went
            BewegingData.zet(p, "rit", r.id());
            p.snapTo(thuis.x, thuis.y, thuis.z);
            Z8Banen.tik(p);
            helper.assertTrue(p.position().distanceTo(thuis) < 1 && BewegingData.tekst(p, "rit").isEmpty(), r.id() + ": travelling away ends the trip there");
        }
        weg(helper, p);
        helper.succeed();
    }

    private static void geland(GameTestHelper helper, ServerPlayer p, Banen.Rit r, BlockPos uit, String hoe) {
        helper.assertTrue(!p.isPassenger() && p.position().distanceTo(Vec3.atBottomCenterOf(uit)) < 1.5 && p.fallDistance == 0
                && BewegingData.tekst(p, "rit").isEmpty(), r.id() + " " + hoe + ": put down at its end, not " + p.position());
    }

    @GuhTest(template = "empty", batch = B)
    public static void puzzelsMetZijnTweeen(GameTestHelper helper) {
        ServerPlayer p = speler(helper), q = speler(helper);
        List<String> melds = new ArrayList<>();
        NpcApi.MeldHaak haak = (x, soort, w) -> {
            if (soort.equals(Z8Ids.MELD) && (x == p || x == q)) {
                melds.add((x == p ? "p:" : "q:") + w);
            }
        };
        NpcApi.MELD.add(haak);
        try {
            for (String id : Z8Puzzels.PUZZELS) {
                helper.assertTrue(Z8Ids.MELDINGEN.contains("puzzel_" + id), "meld of " + id);
                Z8Puzzels.open(p, id);
                Z8Puzzels.open(q, id);
                // q makes a mistake in the middle of p's
                if (id.equals("beer")) {
                    Z8Puzzels.kies(q, 2);
                    Z8Puzzels.kies(q, 2);   // (6, 0, 0): tips over
                    Z8Puzzels.kies(q, 7);
                } else {
                    Z8Puzzels.kies(q, 0);
                    Z8Puzzels.kies(q, 3);
                    Z8Puzzels.kies(q, 42);
                }
                helper.assertTrue(id.equals(Z8Puzzels.open(q)) && !BewegingData.opgelost(q, id), id + ": a mistake does not solve or close it");
                helper.assertTrue(Z8Puzzels.losOp(p) && BewegingData.opgelost(p, id), id + ": p solves it");
                helper.assertTrue(Z8Puzzels.losOp(q) && BewegingData.opgelost(q, id), id + ": q still can, after a mistake");
                Z8Puzzels.open(p, id);
                helper.assertTrue(Z8Puzzels.losOp(p), id + ": again");
                helper.assertTrue(melds.stream().filter(m -> m.equals("p:puzzel_" + id)).count() == 2 && melds.stream().filter(m -> m.equals("q:puzzel_" + id)).count() == 1,
                        id + ": one meld per time solved: " + melds);
            }
            // beer: from every state that can be reached, the top can be reached (no dead end)
            boolean[][][] goed = new boolean[7][7][7];
            for (int ronde = 0; ronde < 30; ronde++) {
                for (int a = 6; a >= 0; a--) {
                    for (int b = 6; b >= 0; b--) {
                        for (int c = 6; c >= 0; c--) {
                            int hi = Math.max(a, Math.max(b, c)), lo = Math.min(a, Math.min(b, c));
                            goed[a][b][c] |= lo == 6 || hi - lo <= Z8Puzzels.SCHEEF && (a < 6 && goed[a + 1][b][c] || b < 5 && goed[a][b + 2][c] || c < 4 && goed[a][b][c + 3]);
                        }
                    }
                }
            }
            helper.assertTrue(goed[0][0][0], "the kettle can go up");
            // the pulleys without the quest: no sandwich, no meld
            int n = melds.size();
            Z8Puzzels.katrol(p, 1);
            helper.assertTrue(melds.size() == n, "no sandwich without the quest");
        } finally {
            NpcApi.MELD.remove(haak);
        }
        Language t = Language.getInstance();
        for (String id : Z8Puzzels.PUZZELS) {
            for (String d : List.of("titel", "onder", "intro", "weer", "stand", "klaar")) {
                helper.assertTrue(t.has(Z8Puzzels.K + id + "." + d), "text " + id + "." + d);
            }
        }
        for (int i = 0; i < Z8Puzzels.GEWICHTEN; i++) {
            helper.assertTrue(t.has(Z8Puzzels.K + "hert.gewicht." + i) && (i == 4 || t.has(Z8Puzzels.K + "hert.goed." + i)), "weight " + i);
        }
        for (int i = 0; i < Z8Puzzels.LINTEN; i++) {
            helper.assertTrue(t.has(Z8Puzzels.K + "zwaan.lint." + i) && (i == 5 || t.has(Z8Puzzels.K + "zwaan.goed." + i)), "ribbon " + i);
        }
        weg(helper, p);
        weg(helper, q);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B)
    public static void scenesEindigenEenKeer(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Language t = Language.getInstance();
        helper.assertTrue(Z8Scenes.DEFS.keySet().containsAll(Z8Ids.SCENES) && Z8Ids.SCENES.containsAll(Z8Scenes.DEFS.keySet()), "exactly the contract's scenes");
        List<String> melds = new ArrayList<>();
        NpcApi.MeldHaak haak = (x, soort, w) -> {
            if (soort.equals(Z8Ids.MELD) && x == p) {
                melds.add(w);
            }
        };
        NpcApi.MELD.add(haak);
        try {
            for (Z8Scenes.Def d : Z8Scenes.DEFS.values()) {
                helper.assertTrue(d.meld() == null || Z8Ids.MELDINGEN.contains(d.meld()), "meld " + d.meld());
                helper.assertTrue(t.has(Z8Scenes.S + d.id() + ".titel") && t.has(Z8Scenes.S + d.id() + ".onder"), "title " + d.id());
                for (int i = 0; i < d.regels(); i++) {
                    helper.assertTrue(t.has(Z8Scenes.S + d.id() + "." + i), "line " + d.id() + "." + i);
                }
                helper.assertTrue(!t.has(Z8Scenes.S + d.id() + "." + d.regels()), "no line too many: " + d.id());
                // told as text: read to the end (twice reported: still one end)
                melds.clear();
                BewegingData.zet(p, "scene", d.id());
                Z8Scenes.hervat(p);
                helper.assertTrue(d.id().equals(Z8Scenes.bezigMet(p)) && !Z8Scenes.isFilm(p), d.id() + " as text");
                Z8Scenes.speel(p, d.id());   // (asked again while it runs: not twice)
                Praat.antwoord(p, null, -1);
                Praat.antwoord(p, null, -1);
                helper.assertTrue(!Z8Scenes.bezig(p) && melds.equals(d.meld() == null ? List.of() : List.of(d.meld())), d.id() + ": one end, " + melds);
                helper.assertTrue(BewegingData.tekst(p, "scene").isEmpty(), d.id() + " forgotten");
                if (d.film() == null) {   // the normal way, then logging out in the middle
                    Z8Scenes.speel(p, d.id());
                    Z8Scenes.uitgelogd(p);
                    helper.assertTrue(!Z8Scenes.bezig(p) && d.id().equals(BewegingData.tekst(p, "scene")), d.id() + ": cut off, remembered");
                    melds.clear();
                    Z8Scenes.hervat(p);
                    Praat.antwoord(p, null, -1);
                    helper.assertTrue(melds.equals(d.meld() == null ? List.of() : List.of(d.meld())), d.id() + " after the login: " + melds);
                }
            }
            // the raid's end: one after the other
            melds.clear();
            Z8Scenes.speel(p, "medaille+brief+knabbel");
            for (String id : List.of("medaille", "brief", "knabbel")) {
                helper.assertTrue(id.equals(Z8Scenes.bezigMet(p)), "in a row: " + id + " is on, not " + Z8Scenes.bezigMet(p));
                Praat.antwoord(p, null, -1);
            }
            helper.assertTrue(!Z8Scenes.bezig(p), "all three done");
            Z8Scenes.speel(p, "tafel+mol_boven");
            Z8Scenes.spoel(p);
            helper.assertTrue(melds.equals(List.of("tafel", "mol_boven")) && !Z8Scenes.bezig(p), "the quest robot runs them off: " + melds);
            Z8Scenes.speel(p, "onzin");
            helper.assertTrue(!Z8Scenes.bezig(p), "an unknown scene does nothing");
        } finally {
            NpcApi.MELD.remove(haak);
        }
        for (String id : List.of(Z8Films.SCHUIFT, Z8Films.FINALE, Z8Films.TROON)) {
            Cutscene s = Cutscene.van(id);
            helper.assertTrue(s != null && s.pauzes().length == 0, id + " runs on by itself");
            helper.assertTrue(t.has(s.titelKey()), id + " title");
            for (Cutscene.Zeg z : s.zinnen()) {
                helper.assertTrue(t.has(s.tekstKey(z.key())), "subtitle " + id + "." + z.key());
                helper.assertTrue(z.t() + z.ticks() <= s.duur(), "subtitle in time " + id + "." + z.key());
                int n = t.getOrDefault(s.tekstKey(z.key())).length();
                helper.assertTrue(z.ticks() >= n * 0.62, "subtitle " + id + "." + z.key() + " stays long enough: " + n + " characters in " + z.ticks());
            }
            helper.assertTrue(!t.has(s.tekstKey(String.valueOf(s.zinnen().size()))), id + ": every subtitle is used");
            helper.assertTrue(s.duur() < 20 * 115, id + " takes " + s.duur() / 20 + " s");
        }
        helper.assertTrue(Z8Films.tijd(Z8Films.FINALE, "pop") > 0 && Z8Films.tijd(Z8Films.FINALE, "terug") > Z8Films.tijd(Z8Films.FINALE, "rem"), "the finale's moments");
        weg(helper, p);
        helper.succeed();
    }

    /** The films run out on the server (a client that can not show them: after a moment) with one meld; another one waits its turn. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void filmsLopenAf(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Vec3 thuis = p.position();
        List<String> melds = new ArrayList<>();
        NpcApi.MeldHaak haak = (x, soort, w) -> {
            if (soort.equals(Z8Ids.MELD) && x == p) {
                melds.add(w);
            }
        };
        NpcApi.MELD.add(haak);
        Z8Scenes.speel(p, "troonzaal8");
        helper.assertTrue(!Z8Scenes.isFilm(p) && "troonzaal8".equals(Z8Scenes.bezigMet(p)), "a player without a client gets the text");
        Praat.antwoord(p, null, -1);
        Z8Scenes.testFilm = true;
        Z8Scenes.speel(p, "burcht_schuift+finale+troonzaal8");
        helper.assertTrue(Z8Scenes.isFilm(p) && "burcht_schuift".equals(Z8Scenes.bezigMet(p)), "the first film is on");
        for (int k = 1; k < 20; k++) {   // (a mock player is not ticked by the server)
            helper.runAfterDelay(k * 5, () -> net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p)));
        }
        helper.runAfterDelay(120, () -> {
            Z8Scenes.testFilm = false;
            NpcApi.MELD.remove(haak);
            helper.assertTrue(!Z8Scenes.bezig(p) && melds.equals(List.of("burcht_schuift", "finale")), "all films ended, each with one meld: " + melds + " still " + Z8Scenes.bezigMet(p));
            helper.assertTrue(p.position().distanceTo(thuis) < 4, "the viewer never moved");
            weg(helper, p);
            helper.succeed();
        });
    }
}
