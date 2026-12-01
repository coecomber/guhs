package nl.juiced.guhs.feature.vadsrijk.zone9.spelen.potje;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Deelnemer;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.LeenItem;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Lintjes;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Potje;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Stopreden;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelData;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.Z8SpelKern;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.Z9Spelen;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.Z9SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Dag;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Plek;
import nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Taak;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** Zone 9, slice spelen, part B: the rhythm games, the apples and the boards on zone 8's game core. */
public class Z9SpelenPotjeGameTests {
    private static final String BATCH = "z9_spelen_potje";

    private static ServerPlayer speler(GameTestHelper h) {
        ServerPlayer p = GuhMockPlayer.of(h);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        Z9Dag.allesOpen = true;
        return p;
    }

    private static void klaar(GameTestHelper h, ServerPlayer p) {
        Z8SpelKern.stop(p, Stopreden.ZELF);
        p.discard();
        Z9Plek.testWeg();
        Z9Dag.allesOpen = false;
        h.succeed();
    }

    /** Puts every spot of a floor (and of the range) round a place in the test, in their real shape. */
    private static void verhuis(Vec3 naar, String... ids) {
        Vec3 o = Z9Plek.nodig(ids[0]);
        List<Vec3> l = new ArrayList<>();
        for (String id : ids) {
            l.add(Z9Plek.nodig(id).subtract(o).add(naar));
        }
        for (int i = 0; i < ids.length; i++) {
            Z9Plek.test(ids[i], l.get(i));
        }
    }

    private static void verhuis(Vec3 naar, Ritme9.Vloer v) {
        List<String> l = new ArrayList<>();
        switch (v.id()) {
            case "z9_koor" -> {
                for (int i = 1; i <= 8; i++) {
                    l.add("z9_09_toon_" + i);
                }
                l.add("z9_09_koor_spel");
            }
            case "z9_dans" -> {
                for (int i = 1; i <= 12; i++) {
                    l.add("z9_05_tegel_" + i);
                }
                l.add("z9_05_balzaal");
            }
            case "z9_spin" -> l.add("z9_13_spin");
            default -> l.add("z9_vuur");
        }
        verhuis(naar, l.toArray(String[]::new));
    }

    private static int leen(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            n += p.getInventory().getItem(i).getItem() instanceof LeenItem ? 1 : 0;
        }
        return n;
    }

    private static List<String> luister(ServerPlayer p, NpcApi.MeldHaak[] haak) {
        List<String> l = new ArrayList<>();
        haak[0] = (x, s, w) -> {
            if (x == p) {
                l.add(s + ":" + w);
            }
        };
        NpcApi.MELD.add(haak[0]);
        return l;
    }

    private static long keer(List<String> l, String s) {
        return l.stream().filter(s::equals).count();
    }

    /** The floors: tiles in their tale, every step can be walked in time, every note has a tile and a tone. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void vloeren(GameTestHelper h) {
        for (Ritme9.Vloer v : Ritme9.ALLE) {
            List<Vec3> l = v.tegels().get();
            h.assertTrue(l.size() == v.toon().length, v.id() + ": a tone for every tile");
            for (Vec3 t : l) {
                h.assertTrue(Z9WereldPlekken.sprookje((int) t.x, (int) t.z, 2) != null, v.id() + ": a tile outside its tale " + t);
            }
            for (int i = 0; i < v.wijs().length; i++) {
                h.assertTrue(v.wijs()[i] >= 0 && v.wijs()[i] < l.size(), v.id() + ": beat " + i);
                if (i > 0) {
                    double ver = l.get(v.wijs()[i]).distanceTo(l.get(v.wijs()[i - 1])) - 1.5 * v.straal();
                    h.assertTrue(ver / v.tel() < 0.2, v.id() + ": beat " + i + " asks " + ver + " blocks in " + v.tel() + " ticks (walking does 0.216 a tick)");
                }
            }
            h.assertTrue(Arrays.stream(v.grenzen()).allMatch(g -> g > 0 && g <= v.wijs().length * 2), v.id() + ": star bounds");
        }
        h.assertTrue(Appels.appel(0, 0).distanceTo(Z9Plek.nodig("z9_04_appelschot")) < 14, "Tukje's apple is near enough");
        for (int k = 2; k < Appels.PIJLEN; k++) {
            h.assertTrue(Appels.appel(k, 33).distanceTo(Z9Plek.nodig("z9_04_appelschot")) < 18, "apple " + k);
        }
        h.succeed();
    }

    /** Every game has a name in both languages (zone 8's core reads its own prefix) and its texts. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void teksten(GameTestHelper h) {
        for (String taal : List.of("nl_nl", "en_us")) {
            JsonObject t;
            try (InputStreamReader r = new InputStreamReader(Z9SpelenPotjeGameTests.class.getResourceAsStream("/assets/guhs/lang/" + taal + ".json"), StandardCharsets.UTF_8)) {
                t = JsonParser.parseReader(r).getAsJsonObject();
            } catch (java.io.IOException ex) {
                throw new IllegalStateException(ex);
            }
            for (Ritme9.Vloer v : Ritme9.ALLE) {
                h.assertTrue(t.has(Ritme9.soort(v).naamKey()), taal + ": " + v.id());
                h.assertTrue(v.quest().isEmpty() || t.has(Z9Taak.K + "hulp." + v.id()), taal + ": help of " + v.id());
            }
            h.assertTrue(t.has(Appels.soort().naamKey()) && t.has(Z9Taak.K + "hulp.z9_appel"), taal + ": apples");
            Borden.ALLE.values().forEach(s -> h.assertTrue(t.has(s.naamKey()), taal + ": " + s.id()));
        }
        for (String s : List.of("koor", "bal", "spin", "dansen", "appelschieten")) {
            h.assertTrue(Z9Spelen.starts().containsKey(s), "no game " + s);
        }
        h.succeed();
    }

    /** On the right tile at every beat: all points, one meld each, no ribbons and no cup points; the core is free again. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void opDeMaat(GameTestHelper h) {
        ServerPlayer p = speler(h);
        NpcApi.MeldHaak[] haak = new NpcApi.MeldHaak[1];
        List<String> l = luister(p, haak);
        int lint = Lintjes.aantal(p);
        int[] beker = Z8SpelData.get(h.getLevel().getServer()).stand();
        for (Ritme9.Vloer v : Ritme9.ALLE) {
            verhuis(h.absoluteVec(new Vec3(2.5, 2, 2.5)), v);
            l.clear();
            h.assertTrue(Z9Potjes.ritme(p, v), v.id() + " starts");
            Potje w = Z8SpelKern.potje(p);
            h.assertTrue(w instanceof Ritme9, v.id() + " runs on the core");
            h.assertTrue(p.position().distanceTo(v.tegels().get().get(v.wijs()[0])) < 0.5, v.id() + ": on the first tile");
            w.meteen();
            Deelnemer d = w.deelnemer(p);
            nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern.RitmeSpel r = ((Ritme9) w).ritme(d);
            int n = 0;
            while (Z8SpelKern.bezig(p) && n++ < 3000) {
                p.snapTo(v.tegels().get().get(v.wijs()[r.komend()]));
                w.stapVoorTest();
            }
            h.assertTrue(r.geraakt() == v.wijs().length && d.score == v.wijs().length * 2, v.id() + ": all of them, perfect: " + r.geraakt() + " / " + d.score);
            h.assertTrue(keer(l, "z9spel:" + v.gespeeld() + ":gespeeld") == 1, v.id() + ": " + l);
            h.assertTrue(v.verhaal().isEmpty() ? l.stream().noneMatch(x -> x.startsWith("z9:")) : keer(l, "z9:" + v.verhaal()) == 1, v.id() + ": " + l);
            h.assertTrue(!Z8SpelKern.bezig(p) && Z8SpelKern.potje(p) == null, v.id() + ": free again");
            h.assertTrue(Z9Dag.best(p, v.id()) == v.wijs().length * 2, v.id() + ": remembered");
            w.stapVoorTest();
            h.assertTrue(w.dingen() == 0, v.id() + ": nothing left");
        }
        NpcApi.MELD.remove(haak[0]);
        h.assertTrue(Lintjes.aantal(p) == lint && Arrays.equals(beker, Z8SpelData.get(h.getLevel().getServer()).stand()), "no ribbons, no cup points");
        klaar(h, p);
    }

    /** Standing beside the tiles: no star, no story meld; with the quest running the third miss is helped. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void drieKeerMis(GameTestHelper h) {
        ServerPlayer p = speler(h);
        Ritme9.Vloer v = Ritme9.KOOR;
        verhuis(h.absoluteVec(new Vec3(2.5, 2, 2.5)), v);
        NpcApi.MeldHaak[] haak = new NpcApi.MeldHaak[1];
        List<String> l = luister(p, haak);
        Questlog.neemAan(p, Quests.van("z9_le1_koor"));
        for (int keer = 1; keer <= 3; keer++) {
            h.assertTrue(Z9Potjes.ritme(p, v), "starts");
            Potje w = Z8SpelKern.potje(p);
            w.meteen();
            for (int n = 0; Z8SpelKern.bezig(p) && n < 3000; n++) {
                p.snapTo(v.midden());
                w.stapVoorTest();
            }
            h.assertTrue(keer(l, "z9:koor") == (keer == 3 ? 1 : 0), "time " + keer + ": " + l);
        }
        h.assertTrue(keer(l, "z9spel:koor:gespeeld") == 3, "played three times");
        NpcApi.MELD.remove(haak[0]);
        klaar(h, p);
    }

    /** Six arrows: Tukje's apple is the meld (once), the bow is only there during the game, the apples go away. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void appels(GameTestHelper h) {
        Vec3 a = new Vec3(0, 0, 0), b = new Vec3(0, 0, -10);
        h.assertTrue(Appels.langs(a, b, new Vec3(0.4, 0, -5)) < 0.41 && Appels.langs(a, b, new Vec3(0, 3, -5)) > 2.9 && Appels.langs(a, b, new Vec3(0, 0, -12)) > 1.9, "passing a point");
        ServerPlayer p = speler(h);
        verhuis(h.absoluteVec(new Vec3(2.5, 2, 2.5)), "z9_04_appelschot", "z9_04_tukje", "z9_04_schijf_1", "z9_04_schijf_2", "z9_04_schijf_3", "z9_04_schijf_4");
        NpcApi.MeldHaak[] haak = new NpcApi.MeldHaak[1];
        List<String> l = luister(p, haak);
        h.assertTrue(Appels.start(p) && leen(p) == 1, "a loan bow");
        h.assertTrue(((LeenItem) Z9SpelenRegistry.BOOG.get()).spelen.contains(Z8SpelKern.spel(p)), "the bow belongs to this game");
        Appels w = (Appels) Z8SpelKern.potje(p);
        w.meteen();
        Deelnemer d = w.deelnemer(p);
        for (int k = 0; k < Appels.PIJLEN; k++) {
            w.stapVoorTest();
            Vec3 oog = p.getEyePosition(), m = Appels.appel(k, w.tikken());
            h.assertTrue(w.raak(d, oog, oog.add(m.subtract(oog).scale(1.1))), "straight at apple " + k);
            h.assertTrue(!w.raak(d, oog, oog.add(m.subtract(oog).scale(1.1).add(0, 3, 0))), "over apple " + k);
            h.assertTrue(w.dingen() == (k < 2 ? 0 : 1), "apple " + k + " in the world: " + w.dingen());
            w.tel(d, k != 1);
            for (int i = 0; i < Appels.HERLAAD && Z8SpelKern.bezig(p); i++) {
                w.stapVoorTest();
            }
        }
        h.assertTrue(!Z8SpelKern.bezig(p) && leen(p) == 0, "over, the bow is gone");
        w.stapVoorTest();
        h.assertTrue(w.dingen() == 0, "no apples left");
        h.assertTrue(keer(l, "z9:appelschot") == 1 && keer(l, "z9spel:appelschieten:gespeeld") == 1 && d.score == Appels.PIJLEN - 1, "melds: " + l + " " + d.score);
        NpcApi.MELD.remove(haak[0]);
        klaar(h, p);
    }

    /** Whatever ends it: no game, no bow, no prop, attacks free again; and the full bag is refused without losing anything. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void opruimen(GameTestHelper h) {
        record Reden(String naam, Consumer<ServerPlayer> doe) {
        }
        List<Reden> redenen = List.of(new Reden("log-out", p -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(p))), new Reden("faint", p -> Haken.FLAUW.forEach(x -> {
            try {
                x.accept(p);
            } catch (RuntimeException ex) {
                // (another slice and a mock player)
            }
        })), new Reden("dimension", p -> Z8SpelKern.stop(p, Stopreden.DIMENSIE)), new Reden("teleport", p -> {
            p.snapTo(p.getX() + 40, p.getY(), p.getZ());
            Z8SpelKern.potje(p).stapVoorTest();
        }));
        Vec3 o = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        for (Reden r : redenen) {
            for (boolean ritme : new boolean[] {true, false}) {
                ServerPlayer p = speler(h);
                verhuis(o, Ritme9.SPINNEN);
                verhuis(o, "z9_04_appelschot", "z9_04_tukje", "z9_04_schijf_1", "z9_04_schijf_2", "z9_04_schijf_3", "z9_04_schijf_4");
                h.assertTrue(ritme ? Z9Potjes.ritme(p, Ritme9.SPINNEN) : Appels.start(p), r.naam() + ": starts");
                Potje w = Z8SpelKern.potje(p);
                w.meteen();
                w.stapVoorTest();
                w.stapVoorTest();
                h.assertTrue(!Z9Taak.start(p, new nl.juiced.guhs.feature.vadsrijk.zone9.spelen.kern.Z9Rit("kabel", List.of(o, o.add(1, 0, 0)), 0.5, 0, o, 0, null)), "one game at a time");
                r.doe().accept(p);
                h.assertTrue(!Z8SpelKern.bezig(p) && Z8SpelKern.potje(p) == null && leen(p) == 0, r.naam() + " (" + ritme + "): cleaned up");
                w.stapVoorTest();
                h.assertTrue(w.dingen() == 0, r.naam() + ": nothing in the world");
                p.discard();
                Z9Plek.testWeg();
            }
        }
        ServerPlayer p = speler(h);
        for (int i = 0; i < 36; i++) {
            p.getInventory().setItem(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
        }
        verhuis(o, "z9_04_appelschot", "z9_04_tukje");
        h.assertTrue(!Appels.start(p) && !Z8SpelKern.bezig(p) && p.getInventory().countItem(net.minecraft.world.item.Items.STICK) == 36, "a full bag: refused, nothing lost");
        klaar(h, p);
    }

    /** The boards: the right game at every place; a time lower is better, a distance higher. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void borden(GameTestHelper h) {
        for (String[] x : new String[][] {{"z9_03_bord", "niesbaan"}, {"z9_12_testrondje", "linksom"}, {"z9_07_blubs", "bedjes"}, {"z9_10_klim_start", "klim"}}) {
            h.assertTrue(Borden.hier(BlockPos.containing(Z9Plek.nodig(x[0])).offset(2, 0, 1)).equals(x[1]), x[0]);
        }
        h.assertTrue(Borden.hier(BlockPos.ZERO).isEmpty(), "nowhere else");
        ServerPlayer p = speler(h);
        Z8SpelData d = Z8SpelData.get(h.getLevel().getServer());
        for (String s : Borden.ALLE.keySet()) {
            boolean lager = Borden.ALLE.get(s).lagerIsBeter();
            Borden.zet(p, s, 50);
            Borden.zet(p, s, lager ? 70 : 30);
            h.assertTrue(d.beste(p.getUUID(), "z9_" + s) == 50, s + ": the best stays");
            Borden.zet(p, s, lager ? 40 : 60);
            h.assertTrue(d.beste(p.getUUID(), "z9_" + s) == (lager ? 40 : 60), s + ": a better one");
            h.assertTrue(d.top("z9_" + s, true).stream().anyMatch(r -> r.speler().equals(p.getUUID())) && d.top("z9_" + s, false).stream().filter(r -> r.speler().equals(p.getUUID())).count() == 1,
                    s + ": one line on the boards");
            h.assertTrue(Z8SpelKern.soorten().stream().noneMatch(k -> k.id().startsWith("z9_")), "the tournament's own boards don't know them");
        }
        Borden.open(p, BlockPos.containing(Z9Plek.nodig("z9_03_bord")));
        klaar(h, p);
    }
}
