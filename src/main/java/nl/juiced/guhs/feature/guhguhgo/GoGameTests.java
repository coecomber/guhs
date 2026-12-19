package nl.juiced.guhs.feature.guhguhgo;

import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.13.1 GuhGuh GO: the commands exist for everyone; rewards from a fake API are handed out (titles quietly + an item, the
 * unknown ones left in the queue) and acked; handing out is idempotent (a lost ack doesn't give a second plushie), a full
 * bag drops the item at the player's feet; with the API down (nothing listening) a poll just ends, counted, no exception;
 * without a key nothing is called at all. Every test has its own batch: they change the feature's static test hooks.
 * Run: {@code gradlew runGameTestServer -Pgt=GoGameTests}.
 */
public class GoGameTests {
    private static final String EMPTY = "empty";
    private static final String SLEUTEL = "test-sleutel-1234567890";

    /** A call the fake API got. */
    record Vraag(String methode, String pad, String body) {
    }

    /** A fake API: remembers every call and answers with {@code antwoord(methode, pad)} (200). */
    static List<Vraag> nepApi(BiFunction<String, String, String> antwoord) {
        List<Vraag> vragen = Collections.synchronizedList(new ArrayList<>());
        GoKoppeling.vervoer = (methode, pad, body, sleutel) -> {
            vragen.add(new Vraag(methode, pad, body == null ? "" : body));
            if (!SLEUTEL.equals(sleutel)) {
                return CompletableFuture.completedFuture(new GoKoppeling.Antwoord(403, "{}"));
            }
            return CompletableFuture.completedFuture(new GoKoppeling.Antwoord(200, antwoord.apply(methode, pad)));
        };
        return vragen;
    }

    /** The feature on (test key), the regular poll off (only the test polls). */
    private static void aan() {
        GoConfig.testSleutel = SLEUTEL;
        GoConfig.testApi = null;
        GoKoppeling.testGeenTik = true;
        GoCommando.vergeet();
    }

    /** Back to normal (the config: off without the key file). */
    private static void herstel() {
        GoConfig.testSleutel = null;
        GoConfig.testApi = null;
        GoConfig.vergeet();
        GoKoppeling.vervoer = GoKoppeling::http;
        GoKoppeling.testGeenTik = false;
        GoKoppeling.gestopt();
        GoCommando.vergeet();
    }

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = nl.juiced.guhs.gametest.GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        p.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        return p;
    }

    private static void weg(GameTestHelper helper, ServerPlayer p) {
        helper.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
    }

    private static int aantal(ServerPlayer p, net.minecraft.world.item.Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(item)) {
                n += s.getCount();
            }
        }
        return n;
    }

    private static String beloning(long id, UUID uuid, String soort, String waarde) {
        return "{\"id\":" + id + ",\"uuid\":\"" + uuid + "\",\"soort\":\"" + soort + "\",\"waarde\":\"" + waarde + "\",\"reden\":\"test\"}";
    }

    // =====================================================================================================================

    /** /guhs go koppel | status | ontkoppel exist for every player; the titles and texts are there; off = no call at all. */
    @GuhTest(template = EMPTY, batch = "guhguhgo_1")
    public static void goCommandosEnTeksten(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        var root = server.getCommands().getDispatcher().getRoot().getChild("guhs");
        var go = root == null ? null : root.getChild("go");
        helper.assertTrue(go != null && go.getChild("koppel") != null && go.getChild("status") != null && go.getChild("ontkoppel") != null,
                "/guhs go koppel | status | ontkoppel");
        var gewoon = server.createCommandSourceStack().withPermission(
                net.minecraft.server.permissions.LevelBasedPermissionSet.forLevel(net.minecraft.server.permissions.PermissionLevel.byId(0)));
        helper.assertTrue(root.canUse(gewoon) && go.canUse(gewoon) && go.getChild("koppel").canUse(gewoon) && go.getChild("status").canUse(gewoon)
                && go.getChild("ontkoppel").canUse(gewoon), "every player may use them");
        Language lang = Language.getInstance();
        for (String id : GoTitels.IDS) {
            Titels.Titel t = Titels.van(id);
            helper.assertTrue(t != null && lang.has(t.naamSleutel()) && lang.has("gui.guhs.titels.hint." + id), "title " + id + " with name and hint");
        }
        for (String k : List.of("hulp", "koppel.code", "koppel.kopieer", "koppel.al", "status.ja", "status.nee", "ontkoppel.ja", "ontkoppel.nee", "uit",
                "onbereikbaar", "wacht", "titel.nieuw", "item.nieuw", "item.vol")) {
            helper.assertTrue(lang.has("gui.guhs.guhguhgo." + k), "text " + k);
        }
        for (String item : GoLevering.ITEMS) {
            helper.assertTrue(GoLevering.item(item) != null, "the item " + item + " exists");
        }
        helper.assertTrue(GoLevering.item("minecraft:diamond") == null, "only cosmetic items from the list");

        ServerPlayer p = speler(helper);
        try {
            // off (no key): no call, ever
            herstel();
            GoConfig.testSleutel = "";
            List<Vraag> vragen = nepApi((m, pad) -> "{}");
            GoKoppeling.testGeenTik = true;
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "guhs go koppel");
            helper.assertTrue(vragen.isEmpty() && !GoKoppeling.poll(server, List.of(p.getUUID())), "off: nothing is called");
            // on: the three commands ask the API (with the player's uuid and name)
            aan();
            vragen = nepApi((m, pad) -> pad.startsWith("/api/mc/koppelcode") ? "{\"code\":\"K7Q4MP\",\"weergave\":\"K7Q-4MP\",\"geldigS\":600,\"gekoppeld\":false}"
                    : pad.startsWith("/api/mc/speler") ? "{\"gekoppeld\":true,\"goNaam\":\"Vadsje\",\"open\":1,\"geleverd\":2}" : "{\"ontkoppeld\":true}");
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "guhs go koppel");
            helper.assertTrue(vragen.size() == 1 && vragen.get(0).methode().equals("POST") && vragen.get(0).pad().equals("/api/mc/koppelcode")
                    && vragen.get(0).body().contains(p.getUUID().toString()) && vragen.get(0).body().contains(p.getGameProfile().name()),
                    "koppel asks a code for this player: " + vragen);
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "guhs go status");
            helper.assertTrue(vragen.size() == 1, "a cooldown: not again within 3 s");
            GoCommando.vergeet();
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "guhs go status");
            GoCommando.vergeet();
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "guhs go ontkoppel");
            helper.assertTrue(vragen.size() == 3 && vragen.get(1).pad().equals("/api/mc/speler?uuid=" + p.getUUID())
                    && vragen.get(2).pad().equals("/api/mc/ontkoppel") && vragen.get(2).body().contains(p.getUUID().toString()), "status + ontkoppel: " + vragen);
        } finally {
            herstel();
            weg(helper, p);
        }
        helper.succeed();
    }

    /** A poll against a fake API: the title (quietly) and the plushie are given and acked; unknown rewards stay queued. */
    @GuhTest(template = EMPTY, batch = "guhguhgo_2", timeoutTicks = 200)
    public static void goBeloningenUitgedeeldEnBevestigd(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = speler(helper);
        UUID u = p.getUUID();
        aan();
        String lijst = "{\"beloningen\":[" + String.join(",", beloning(101, u, "titel", GoTitels.GUHJAGER), beloning(102, u, "item", "guhs:knuffel_mint"),
                beloning(103, u, "item", "minecraft:diamond"), beloning(104, u, "titel", "bestaat_niet"), beloning(105, u, "hoed", "x"),
                beloning(106, UUID.randomUUID(), "titel", GoTitels.PIONIER)) + "]}";
        List<Vraag> vragen = nepApi((m, pad) -> m.equals("GET") ? lijst : "{\"bevestigd\":2}");
        int polls = GoKoppeling.POLLS.get();
        helper.assertTrue(!GoTitels.heeft(p, GoTitels.GUHJAGER), "no title yet");
        helper.assertTrue(GoKoppeling.poll(server, List.of(u)), "the poll starts");
        helper.succeedWhen(() -> {
            helper.assertTrue(GoKoppeling.POLLS.get() > polls, "the poll ended");
            try {
                helper.assertTrue(vragen.size() == 2 && vragen.get(0).pad().equals("/api/mc/beloningen?uuids=" + u), "first the rewards: " + vragen);
                helper.assertTrue(vragen.get(1).pad().equals("/api/mc/beloningen/ack") && vragen.get(1).body().replace(" ", "").equals("{\"ids\":[101,102]}"),
                        "then the ack of exactly the given ones: " + vragen.get(1));
                Titels.Titel t = Titels.van(GoTitels.GUHJAGER);
                helper.assertTrue(GoTitels.heeft(p, GoTitels.GUHJAGER) && t != null && Titels.heeft(p, t) && Titels.kies(p, t.id()) && Titels.actief(p) == t,
                        "Guhjager is earned and can be chosen");
                helper.assertTrue(!GoTitels.heeft(p, GoTitels.PIONIER), "another player's reward is not given");
                helper.assertTrue(aantal(p, GoLevering.item("guhs:knuffel_mint")) == 1 && aantal(p, Items.DIAMOND) == 0, "one Muntguhknuffel, no diamond");
                helper.assertTrue(!GoKoppeling.poll(server, List.of()), "no players: no poll");
            } finally {
                herstel();
                weg(helper, p);
            }
        });
    }

    /** The same rewards again (the ack got lost): acked again, nothing given twice; a full bag drops the item at the feet. */
    @GuhTest(template = EMPTY, batch = "guhguhgo_3")
    public static void goLeveringIdempotentEnVolleTas(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = speler(helper);
        try {
            UUID u = p.getUUID();
            List<GoLevering.Beloning> lijst = GoKoppeling.beloningen("{\"beloningen\":[" + beloning(201, u, "titel", GoTitels.MAATJE) + ","
                    + beloning(202, u, "item", "guhs:knuffel_golden") + ",{\"kapot\":true}]}");
            helper.assertTrue(lijst.size() == 2, "a broken entry is skipped, got " + lijst);
            helper.assertTrue(GoLevering.lever(server, lijst).equals(List.of(201L, 202L)), "both given and acked");
            helper.assertTrue(GoLevering.lever(server, lijst).equals(List.of(201L, 202L)), "again: acked again");
            helper.assertTrue(GoLevering.lever(server, lijst).equals(List.of(201L, 202L)), "and again");
            var knuffel = GoLevering.item("guhs:knuffel_golden");
            helper.assertTrue(aantal(p, knuffel) == 1 && GoTitels.heeft(p, GoTitels.MAATJE), "one Gouden Guhknuffel and the title, not three");
            helper.assertTrue(!GoTitels.geef(p, GoTitels.MAATJE), "a title is only new once");
            // a full bag: the plushie lands at the feet
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                p.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
            }
            helper.assertTrue(GoLevering.lever(server, GoKoppeling.beloningen("{\"beloningen\":[" + beloning(203, u, "item", "guhs:vlaggetjes") + "]}"))
                    .equals(List.of(203L)), "given (on the ground)");
            var vlag = GoLevering.item("guhs:vlaggetjes");
            List<ItemEntity> opGrond = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(4), e -> e.getItem().is(vlag));
            helper.assertTrue(opGrond.size() == 1 && aantal(p, vlag) == 0, "the bunting lies at the player's feet: " + opGrond.size());
            opGrond.forEach(Entity::discard);
            // the saved list of delivered ids stays small
            for (long id = 1000; id < 1000 + GoLevering.ONTHOUD + 20; id++) {
                GoLevering.onthoud(p, id);
            }
            helper.assertTrue(GoLevering.geleverd(p, 1000 + GoLevering.ONTHOUD + 19) && !GoLevering.geleverd(p, 1000)
                    && nl.juiced.guhs.quest.GuhQuests.saved(p).getLongArray(GoLevering.GELEVERD).orElseThrow().length == GoLevering.ONTHOUD,
                    "at most " + GoLevering.ONTHOUD + " ids remembered, the newest");
        } finally {
            weg(helper, p);
        }
        helper.succeed();
    }

    /** The API is down (nothing listens on the port): the poll and a command just end, counted, without an exception. */
    @GuhTest(template = EMPTY, batch = "guhguhgo_4", timeoutTicks = 400)
    public static void goApiOnbereikbaarGeenCrash(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = speler(helper);
        int poort;
        try (ServerSocket s = new ServerSocket(0)) {
            poort = s.getLocalPort();   // (closed again: nobody listens there)
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        aan();
        GoKoppeling.vervoer = GoKoppeling::http;
        GoConfig.testApi = "http://127.0.0.1:" + poort;
        int fouten = GoKoppeling.FOUTEN.get(), polls = GoKoppeling.POLLS.get();
        helper.assertTrue(GoKoppeling.poll(server, List.of(p.getUUID())), "the poll starts");
        helper.assertTrue(!GoKoppeling.poll(server, List.of(p.getUUID())), "one poll at a time");
        server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "guhs go status");
        helper.succeedWhen(() -> {
            helper.assertTrue(GoKoppeling.POLLS.get() > polls && GoKoppeling.FOUTEN.get() >= fouten + 2, "the poll and the command failed quietly");
            try {
                helper.assertTrue(server.isRunning(), "the server runs on");
            } finally {
                herstel();
                weg(helper, p);
            }
        });
    }
}
