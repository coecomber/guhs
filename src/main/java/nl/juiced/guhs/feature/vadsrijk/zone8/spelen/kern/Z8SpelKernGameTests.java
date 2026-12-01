package nl.juiced.guhs.feature.vadsrijk.zone8.spelen.kern;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import nl.juiced.guhs.feature.vadsrijk.karakter.Karakter;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.scheiding.ThuisWaren;
import nl.juiced.guhs.feature.vadsrijk.zone3.systemen.Z3Data;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.Z8SpelenRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.BekerNpcs;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.Kraam;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.beker.Vierkamp;
import nl.juiced.guhs.feature.vadsrijk.zone8.spelen.pension.GastenBoek;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/** Z8-SPELEN, the core: starting, every way of stopping cleans up, loan items, ribbons, the cup. Run: {@code -Pgt=Z8SpelKern}. */
public class Z8SpelKernGameTests {
    private static final String B = "z8_spelen";

    /** A game with nothing in it but a prop and a bow. */
    static final class NepPotje extends Potje {
        NepPotje(SpelSoort s, ServerLevel l, long seed) {
            super(s, l, seed);
        }

        @Override
        protected void klaarzetten() {
            maak(SpelProp.nieuw(level, soort.midden().get().add(0, 1, 0), 0, "vr_z8_spel_ballon", "textures/vadsrijk/z8spelen/ballon.png", "", 1f));
        }

        @Override
        protected boolean plaats(Deelnemer d, ServerPlayer p) {
            naar(d, p, soort.midden().get(), 0, 0);
            return leen(d, p, Z8SpelenRegistry.BOOG.get());
        }

        @Override
        protected void tik(int t) {
        }

        @Override
        protected int duur() {
            return 100;
        }
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        for (String k : List.copyOf(Lintjes.tag(p).keySet())) {
            Lintjes.tag(p).remove(k);
        }
        return p;
    }

    private static SpelSoort nep(ServerPlayer p) {
        Vec3 m = p.position();
        return new SpelSoort("boog", NepPotje::new, 4, () -> m, 20, () -> m.add(2, 0, 0), new int[] {10, 20, 30}, false, 20, 100, 1);
    }

    private static Potje potje(ServerPlayer p) {
        Potje w = Z8SpelKern.nieuw(nep(p), (ServerLevel) p.level(), List.of(p), false);
        w.begin();
        return w;
    }

    private static void eis(GameTestHelper helper, boolean b, String wat) {
        helper.assertTrue(b, wat);
    }

    private static int leen(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            n += p.getInventory().getItem(i).getItem() instanceof LeenItem ? 1 : 0;
        }
        return n;
    }

    /** Whatever the reason: no game, no prop, no loan item, attacks free again, beside the field when it makes sense. */
    @GuhTest(template = "empty", batch = B)
    public static void opruimen(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        record Reden(String naam, Consumer<ServerPlayer> doe) {
        }
        List<Reden> redenen = List.of(new Reden("uitloggen", p -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(p))),
                new Reden("flauw", p -> Haken.FLAUW.forEach(h -> {
                    try {
                        h.accept(p);
                    } catch (RuntimeException ex) {
                        // (another slice and a mock player)
                    }
                })), new Reden("dimensie", p -> Z8SpelKern.stop(p, Stopreden.DIMENSIE)), new Reden("personage", p -> Karakter.VOOR_WISSEL.forEach(h -> {
                    try {
                        h.accept(p);
                    } catch (RuntimeException ex) {
                        // (another slice and a mock player)
                    }
                })), new Reden("teleport", p -> {
                    p.snapTo(p.getX() + 15, p.getY(), p.getZ());
                    Z8SpelKern.potje(p).stapVoorTest();
                }), new Reden("weglopen", p -> {
                    Potje w = Z8SpelKern.potje(p);
                    for (int i = 0; i < 30 && Z8SpelKern.bezig(p); i++) {
                        p.snapTo(p.getX() + 1, p.getY(), p.getZ());
                        w.stapVoorTest();
                    }
                }), new Reden("zelf", p -> Z8SpelKern.stop(p, Stopreden.ZELF)), new Reden("server", p -> Z8SpelKern.potje(p).stopAlles(Stopreden.SERVER)),
                new Reden("klaar", p -> {
                    Potje w = Z8SpelKern.potje(p);
                    for (int i = 0; i < 200 && Z8SpelKern.bezig(p); i++) {
                        w.stapVoorTest();
                    }
                }));
        for (Reden r : redenen) {
            ServerPlayer p = speler(helper);
            Vec3 m = p.position();
            Potje w = potje(p);
            w.meteen();
            w.stapVoorTest();
            if (!Z8SpelKern.bezig(p) || !"boog".equals(Z8SpelKern.spel(p)) || leen(p) != 1 || w.dingen() != 1 || Spelers.voorAanval(p)) {
                fout.add(r.naam + ": not started right (bezig " + Z8SpelKern.bezig(p) + ", leen " + leen(p) + ", dingen " + w.dingen() + ")");
            }
            r.doe.accept(p);
            if (Z8SpelKern.bezig(p) || Z8SpelKern.potje(p) != null) {
                fout.add(r.naam + ": still busy");
            }
            if (leen(p) != 0) {
                fout.add(r.naam + ": loan item left");
            }
            w.stapVoorTest();
            if (w.dingen() != 0 || Z8SpelKern.lopend().contains(w)) {
                fout.add(r.naam + ": things left");
            }
            if (!Spelers.voorAanval(p)) {
                fout.add(r.naam + ": attacks still off");
            }
            if (List.of("zelf", "klaar", "uitloggen", "server").contains(r.naam) && p.position().distanceToSqr(m.add(2, 0, 0)) > 1) {
                fout.add(r.naam + ": not on the safe spot " + p.position() + " / " + m);
            }
            p.discard();
        }
        eis(helper, fout.isEmpty(), String.join("; ", fout));
        helper.succeed();
    }

    /** A full bag: refused, nothing dropped. A full hotbar: the item moves over and comes back. Loose loan items vanish. */
    @GuhTest(template = "empty", batch = B)
    public static void leenitems(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        for (int i = 0; i < 36; i++) {
            p.getInventory().setItem(i, new ItemStack(Items.STICK));
        }
        eis(helper, (Z8SpelKern.K + "vol").equals(Z8SpelKern.magNiet(p, nep(p))), "full bag refused");
        p.getInventory().setItem(20, ItemStack.EMPTY);
        p.getInventory().setSelectedSlot(3);
        p.getInventory().setItem(3, new ItemStack(Items.DIAMOND));
        eis(helper, Z8SpelKern.magNiet(p, nep(p)) == null, "one slot is enough");
        Potje w = potje(p);
        eis(helper, p.getInventory().getItem(3).is(Z8SpelenRegistry.BOOG.get()) && p.getInventory().getItem(20).is(Items.DIAMOND), "bow in the hand, diamond moved");
        eis(helper, !Z8SpelenRegistry.BOOG.get().onDroppedByPlayer(new ItemStack(Z8SpelenRegistry.BOOG.get()), p), "can't be dropped");
        eis(helper, !Z8SpelKern.begin(p, "taart"), "one game at a time");
        Z8SpelKern.stop(p, Stopreden.ZELF);
        eis(helper, p.getInventory().getItem(3).is(Items.DIAMOND) && p.getInventory().getItem(20).isEmpty(), "everything back in its place");
        ItemStack los = new ItemStack(Z8SpelenRegistry.BOOG.get());
        p.getInventory().setItem(20, los);
        Z8SpelenRegistry.BOOG.get().inventoryTick(los, (ServerLevel) p.level(), p, null);
        eis(helper, p.getInventory().getItem(20).isEmpty(), "a loose one vanishes");
        w.stapVoorTest();
        eis(helper, w.dingen() == 0, "nothing left");
        helper.succeed();
    }

    /** 2 + 3 per star, half after ten a day, nothing for standing still, an impossible score does not count, Uilke after three times. */
    @GuhTest(template = "empty", batch = B)
    public static void lintjes(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        eis(helper, Lintjes.waarde(0, 1) == 2 && Lintjes.waarde(3, 10) == 11 && Lintjes.waarde(3, 11) == 6 && Lintjes.waarde(0, 99) == 1, "values");
        int[] gemeld = {0};
        NpcApi.MeldHaak h = (x, soort, waarde) -> gemeld[0] += x == p && soort.equals(Z8Ids.MELD_SPEL) && waarde.equals("boog:gespeeld") ? 1 : 0;
        NpcApi.MELD.add(h);
        try {
            // standing still
            Potje w = potje(p);
            w.meteen();
            for (int i = 0; i < 120 && Z8SpelKern.bezig(p); i++) {
                w.stapVoorTest();
            }
            eis(helper, Lintjes.aantal(p) == 0 && gemeld[0] == 0, "standing still: nothing (" + Lintjes.aantal(p) + ")");
            // a step is enough to have played; 0 points = no ribbons
            w = potje(p);
            w.meteen();
            Spelinvoer.test(p, new Input(true, false, false, false, false, false, false));
            for (int i = 0; i < 120 && Z8SpelKern.bezig(p); i++) {
                w.stapVoorTest();
            }
            eis(helper, Lintjes.aantal(p) == 0 && gemeld[0] == 1, "played without points: meld, no ribbons");
            // eleven good ones
            for (int k = 0; k < 11; k++) {
                w = potje(p);
                w.meteen();
                w.winVoorTest(30);
            }
            eis(helper, Lintjes.aantal(p) == 10 * 11 + 6 && Lintjes.ster(p, "boog") == 3, "ten full, one half: " + Lintjes.aantal(p));
            // not believable
            int was = Lintjes.aantal(p);
            w = potje(p);
            w.meteen();
            w.winVoorTest(101);
            eis(helper, Lintjes.aantal(p) == was, "an impossible score gives nothing");
            // the story: the third time Uilke helps
            ServerPlayer q = speler(helper);
            for (int k = 0; k < 3; k++) {
                w = potje(q);
                w.verhaal = true;
                w.meteen();
                w.winVoorTest(5);
                eis(helper, Lintjes.ster(q, "boog") == (k == 2 ? 1 : 0), "try " + (k + 1) + ": " + Lintjes.ster(q, "boog"));
            }
        } finally {
            NpcApi.MELD.remove(h);
        }
        helper.succeed();
    }

    /** Two players in one match: one leaves, the other plays on; a Vierkamp runs through every game that exists. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void samen(GameTestHelper helper) {
        ServerPlayer a = speler(helper), b = speler(helper);
        Potje w = Z8SpelKern.nieuw(nep(a), (ServerLevel) a.level(), List.of(a, b), false);
        w.begin();
        w.meteen();
        Z8SpelKern.stop(a, Stopreden.UITGELOGD);
        eis(helper, !Z8SpelKern.bezig(a) && Z8SpelKern.bezig(b) && w.actief().size() == 1 && w.dingen() == 1, "the other plays on");
        Z8SpelKern.stop(b, Stopreden.ZELF);
        w.stapVoorTest();
        eis(helper, w.dingen() == 0 && !w.stapVoorTest(), "all gone: match over");
        eis(helper, QuestMotor.ACTIES.containsKey(Z8Ids.ACTIE_SPEL), "the quest action");
        boolean was = Z8SpelKern.snel;
        Z8SpelKern.snel = true;
        try {
            eis(helper, Vierkamp.begin(a) && Vierkamp.bezig(a), "Vierkamp starts");
            eis(helper, (Z8SpelKern.K + "bezig").equals(Z8SpelKern.magNiet(a, nep(a))), "no other game meanwhile");
            Vierkamp.stop(a);
            Vierkamp.tick();
            eis(helper, !Vierkamp.bezig(a) && !Z8SpelKern.bezig(a), "stopped");
        } finally {
            Z8SpelKern.snel = was;
        }
        helper.succeed();
    }

    /** 10,000 random matches: never more than a point apart; a new week starts at nought and remembers the excuse; saved and loaded. */
    @GuhTest(template = "empty", batch = B)
    public static void beker(GameTestHelper helper) {
        Supplier<ZonedDateTime> klok = Z3Data.KLOK;
        try {
            ZonedDateTime ma = ZonedDateTime.of(2026, 12, 7, 12, 0, 0, 0, ZoneId.of("Europe/Amsterdam"));
            Z3Data.KLOK = () -> ma;
            Z8SpelData d = Z8SpelData.los();
            Random r = new Random(8);
            int som = 0;
            for (int i = 0; i < 10000; i++) {
                int n = 1 + r.nextInt(4);
                som += n;
                d.beker(n);
                int[] s = d.stand();
                int max = Math.max(s[0], Math.max(s[1], s[2])), min = Math.min(s[0], Math.min(s[1], s[2]));
                eis(helper, max - min <= 1, "apart: " + max + " - " + min);
            }
            int[] s = d.stand();
            eis(helper, s[0] + s[1] + s[2] == som, "every point counted");
            UUID id = UUID.randomUUID();
            d.zet(id, "Guh", "taart", 22, false);
            d.zet(id, "Guh", "taart", 18, false);
            d.zet(UUID.randomUUID(), "Vads", "taart", 30, false);
            d.ster(id, "taart", 2);
            d.ster(id, GastenBoek.GASTEN.get(0).id(), 1);
            Z8SpelData e = Z8SpelData.laad(d.bewaar());
            eis(helper, java.util.Arrays.equals(e.stand(), s) && e.top("taart", true).size() == 2 && e.top("taart", false).get(0).score() == 30
                    && e.beste(id, "taart") == 22 && e.ster(id, "taart") == 2, "saved and loaded");
            Z3Data.KLOK = () -> ma.plusDays(6).withHour(23);
            e.kijkWeek();
            eis(helper, java.util.Arrays.equals(e.stand(), s), "Sunday night is still this week");
            Z3Data.KLOK = () -> ma.plusDays(7).withHour(5);
            e.kijkWeek();
            eis(helper, java.util.Arrays.equals(e.stand(), s), "Monday 05:00 too");
            Z3Data.KLOK = () -> ma.plusDays(7).withHour(7);
            eis(helper, e.top("taart", true).isEmpty() && java.util.Arrays.equals(e.stand(), new int[3]) && Z8SpelData.ORDES.contains(e.excuus())
                    && e.top("taart", false).size() == 2, "a new week: nought, an excuse, the eternal board stays");
            // a faster time is better
            e.zet(id, "Guh", "zeepkist", 1300, true);
            eis(helper, e.zet(id, "Guh", "zeepkist", 1200, true) && !e.zet(id, "Guh", "zeepkist", 1250, true) && e.beste(id, "zeepkist") == 1200, "lower is better");
        } finally {
            Z3Data.KLOK = klok;
        }
        helper.succeed();
    }

    /** The kinds of game, their spots and every text they need; the stall's prices; what may go home. */
    @GuhTest(template = "empty", batch = B)
    public static void tabellen(GameTestHelper helper) {
        Language taal = Language.getInstance();
        List<String> fout = new ArrayList<>();
        for (String s : List.of("taart", "boog", "valk", "pension")) {
            SpelSoort x = Z8SpelKern.soort(s);
            if (x == null || x.midden().get() == null || x.veilig().get() == null || x.midden().get().distanceTo(x.veilig().get()) > x.straal() + 40) {
                fout.add(s + ": kind or spot");
            }
        }
        List<String> k = new ArrayList<>(List.of("vol", "bezig", "los", "wacht", "wachtop", "doetmee", "uitnodiging", "geloofniet", "nietsgedaan", "uilke.hulp", "record",
                "uitslag", "bord", "bord.leeg", "weekbord", "weekbord.das", "weekbord.titel", "onthuld.bord.das", "uilke.das", "onthuld.uilke.das", "uilke.eeuwig",
                "uilke.excuus", "onthuld.brie.begin", "kraam.open", "kraam.meer", "kraam.dicht", "kraam.tekort", "kraam.post", "boek.cat", "boek.cat_later"));
        Z8Ids.SPELEN.forEach(s -> k.add("spel." + s));
        for (Stopreden r : List.of(Stopreden.WEGGELOPEN, Stopreden.FLAUW, Stopreden.TELEPORT, Stopreden.DIMENSIE, Stopreden.SCENE, Stopreden.PERSONAGE, Stopreden.ZELF,
                Stopreden.FOUT)) {
            k.add(r.sleutel().substring(Z8SpelKern.K.length()));
        }
        for (int i = 0; i < BekerNpcs.UILKE_ZINNEN; i++) {
            k.add("uilke.wakker." + i);
            k.add("uilke.stand." + i);
        }
        for (String s : List.of("steek", "taart", "boog", "valk", "zeepkist")) {
            k.add("optie." + s);
            k.add("optie.meedoen." + s);
            for (int i = 0; i < BekerNpcs.TIPS; i++) {
                k.add("onthuld.brie.tip." + s + "." + i);
            }
        }
        Z8SpelData.ORDES.forEach(o -> {
            k.add("orde." + o);
            k.add("couplet." + o);
        });
        QuestMotor.EXTRA.values().forEach(l -> l.forEach(o -> {
            if (o.tekstKey().startsWith(Z8SpelKern.K)) {
                k.add(o.tekstKey().substring(Z8SpelKern.K.length()));
            }
        }));
        for (String s : k) {
            if (!taal.has(Z8SpelKern.K + s)) {
                fout.add("no text: " + s);
            }
        }
        for (Kraam.Waar w : Kraam.waren()) {
            if (!taal.has(w.tekstKey()) || !taal.getOrDefault(w.tekstKey()).contains("(" + w.prijs() + " lintjes)")) {
                fout.add("stall text/price: " + w.id());
            }
        }
        for (var d : Z8SpelenRegistry.DECO) {
            if (!ThuisWaren.mag(new ItemStack(d.get().asItem())) || !taal.has("block.guhs." + d.getId().getPath())) {
                fout.add("deco for home: " + d.getId());
            }
        }
        for (String s : new String[] {"vr_z8_leenboog", "vr_z8_taart", "vr_z8_bruidstaart", "vr_z8_valkhandschoen", "vr_z8_marshmallowstok"}) {
            if (!taal.has("item.guhs." + s)) {
                fout.add("item text " + s);
            }
        }
        ServerPlayer p = speler(helper);
        Kraam.Waar deco = Kraam.waren().stream().filter(w -> w.id().equals("deco_taart")).findFirst().orElseThrow();
        eis(helper, !Kraam.koop(p, deco), "no ribbons, no cake");
        Lintjes.geef(p, deco.prijs());
        eis(helper, Kraam.koop(p, deco) && Lintjes.aantal(p) == 0, "bought");
        eis(helper, fout.isEmpty(), String.join("; ", fout));
        helper.succeed();
    }

    /** The rhythm game (pure): perfect, good, wrong, too late, the streak. */
    @GuhTest(template = "empty", batch = B)
    public static void ritme(GameTestHelper helper) {
        RitmeSpel r = new RitmeSpel(new int[] {0, 1, 0}, 10, 2, 4, 1);
        int tel = 0;
        for (int i = 0; i < 20; i++) {
            r.stap();
            tel += r.aftelTel() > 0 ? 1 : 0;
        }
        eis(helper, tel == 1 && r.beat() == 0 && r.raak(0) == RitmeSpel.Oordeel.PERFECT, "count-in, perfect on the beat");
        eis(helper, r.raak(0) == RitmeSpel.Oordeel.NIETS, "once per beat");
        for (int i = 0; i < 8; i++) {
            r.stap();
        }
        eis(helper, r.raak(1) == RitmeSpel.Oordeel.GOED && r.reeks() == 2, "a bit early is good");
        RitmeSpel.Oordeel o = RitmeSpel.Oordeel.NIETS;
        for (int i = 0; i < 20 && o != RitmeSpel.Oordeel.GEMIST; i++) {
            o = r.stap();
        }
        eis(helper, o == RitmeSpel.Oordeel.GEMIST && r.punten() == 3 && r.reeks() == 0 && r.besteReeks() == 2 && r.voorbij() && r.geraakt() == 2, "missed the last one");
        helper.succeed();
    }
}
