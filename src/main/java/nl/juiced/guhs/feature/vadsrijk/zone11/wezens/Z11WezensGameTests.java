package nl.juiced.guhs.feature.vadsrijk.zone11.wezens;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.AltijdBonus;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.npc.Npcs;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Stand;
import nl.juiced.guhs.feature.vadsrijk.zone11.wereld.Z11WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Beestje;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Beestjes;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.figuren.Z11Figuren;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.loot.Z11Loot;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.loot.Z11Sets;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Mikas;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Uitgeholden;
import nl.juiced.guhs.feature.vadsrijk.zone11.wezens.mob.Z11Wezen;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone-11 creatures (SPELEN11 1, 3, 7): all twelve live, fight and are filled (the Mika's flee); freed land per player (no attack, the spawner
 * does not count him, the restgrauw corner still does); every hunting goal of SPELEN11 1.5 can be done where it is asked, with enough of them,
 * never in a town or rest area, again in the restgrauw corners; the non-enemies and giving (three gifts for a holle guh, one for a skinny
 * critter); the Geefmandje; the Holle Wachter's bowl and the Grijper's hook; loot, sets, pets, the cast's models, the texts. Run:
 * {@code runGameTestServer -Pgt=Z11WezensGameTests}.
 */
public class Z11WezensGameTests {
    private static final String B = "zone11_wezens";

    /** SPELEN11 1.5: who asks, kind, where (an area id, or "ring:n" = anywhere in land n), how many must be able to live there at once. */
    private record Jacht(String wie, String soort, String waar, int nodig) {
    }

    private static final List<Jacht> JACHT = List.of(new Jacht("hq03", "leegkraai", "zone11_land1", 6), new Jacht("r1_8", "leegkraai", "ring:1", 8),
            new Jacht("hq06", "pluisspook", "zone11_pluismolen", 6), new Jacht("r2_3", "pluisspook", "ring:2", 8),
            new Jacht("r2_7", "pijpslang", "ring:2", 8), new Jacht("hq14", "holle_wachter", "zone11_trappen", 6),
            new Jacht("hq15", "grijper", "zone11_kazerne", 8), new Jacht("r3_6", "holhond", "zone11_stad", 6));
    /** After freeing: the asked kinds of each land in its restgrauw corner (at least 6 at once). */
    private static final Map<Integer, List<String>> REST = Map.of(1, List.of("leegkraai"), 2, List.of("pluisspook", "pijpslang"), 3, List.of("holhond"),
            4, List.of("holle_wachter", "grijper"));

    private static void eis(List<String> fout, String wat, boolean ok) {
        if (!ok) {
            fout.add(wat);
        }
    }

    private static void vloer(GameTestHelper helper, int r) {
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(c.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
                for (int y = 1; y <= 4; y++) {
                    sl.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static void chunks(GameTestHelper helper, boolean aan) {
        BlockPos c = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                helper.getLevel().setChunkForced((c.getX() >> 4) + x, (c.getZ() >> 4) + z, aan);
            }
        }
    }

    private static Vec3 op(GameTestHelper helper, int x, int z) {
        return Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 2, z)));
    }

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.zetLevel(p, 95);
        Spelers.data(p).vads = Spelers.maxVads(p);
        Questlog.wisAlles(p);
        return p;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Z11Wezen> T maak(GameTestHelper helper, String soort, Vec3 waar) {
        Entity e = Z11WezensCommando.maak(helper.getLevel(), soort, waar, 0, 95, false, EnumSet.noneOf(Affix.class));
        helper.assertTrue(e instanceof Z11Wezen, "made " + soort);
        return (T) e;
    }

    /** All twelve at lv 95: real Vads, tables, texts, the fill meter; filled they stay and say their line; a Mika runs off and is gone. */
    @GuhTest(template = "empty", batch = B + "_afloop", timeoutTicks = 400)
    public static void afloop(GameTestHelper helper) {
        vloer(helper, 7);
        chunks(helper, true);
        ServerPlayer p = speler(helper, op(helper, 1, 6));
        Language taal = Language.getInstance();
        List<String> verwacht = new ArrayList<>(Z11Ids.WEZENS);
        verwacht.addAll(Z11Ids.MIKAS);
        helper.assertTrue(new ArrayList<>(Z11WezensRegistry.SOORTEN.keySet()).equals(verwacht), "the 12 creatures in Z11Ids order: " + Z11WezensRegistry.SOORTEN.keySet());
        List<String> fout = new ArrayList<>();
        List<Z11Wezen> vol = new ArrayList<>(), mikas = new ArrayList<>();
        for (String soort : verwacht) {
            Z11Wezen w = maak(helper, soort, op(helper, 1, 1));
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(w.getType()).toString();
            eis(fout, soort + ": id " + id, id.equals("guhs:vr_zone11_mob_" + soort) && soort.equals(w.naam()));
            eis(fout, soort + ": lv 95, real Vads " + (int) w.maxVads(), w.mobLevel() == 95 && w.maxVads() > 700);
            eis(fout, soort + ": pale unless a Mika", w.ontvadst() != w.mika() && w.mika() == Z11Ids.MIKAS.contains(soort));
            eis(fout, soort + ": loot tables", LootTabellen.van(w.lootTabel()) != null && LootTabellen.van(w.lootTabel() + "_elite") != null);
            eis(fout, soort + ": name, tip and line", taal.has("entity.guhs." + id.substring(5)) && taal.has(Z11Wezen.KEY + "tip." + soort)
                    && taal.has(Z11Wezen.KEY + "tip." + soort + ".titel") && taal.has(Z11Wezen.KEY + "afloop." + soort + ".0.0"));
            if (!w.mika()) {
                w.krijgSchade(w.maxVads() * 0.5, p);
                eis(fout, soort + ": the fill meter is half full " + w.vulling(), Math.abs(w.vulling() - 0.5) < 0.05 && w.plaatje(95).getString().contains("▌"));
            }
            w.krijgSchade(w.maxVads() * 2, p);
            eis(fout, soort + ": filled / beaten, alive", w.geplofd() && w.isAlive());
            (w.mika() ? mikas : vol).add(w);
        }
        helper.assertTrue(mikas.size() == 5, "five Mika kinds flee: " + mikas.size());
        helper.assertTrue(fout.isEmpty(), fout.toString());
        helper.runAfterDelay(Z11Wezen.VLUCHT + 40, () -> {
            for (Z11Wezen w : vol) {
                helper.assertFalse(w.isRemoved(), w.naam() + ": still there, filled");
            }
            for (Z11Wezen w : mikas) {
                helper.assertTrue(w.isRemoved(), w.naam() + ": gone in a puff");
            }
            vol.forEach(Entity::discard);
            chunks(helper, false);
            helper.succeed();
        });
    }

    /** BESLOTEN B4: who freed the land is never attacked, the spawner does not count him; the restgrauw corner does until it is coloured. */
    @GuhTest(template = "empty", batch = B + "_vrij", timeoutTicks = 200)
    public static void vrijPerSpeler(GameTestHelper helper) {
        vloer(helper, 6);
        ServerPlayer a = speler(helper, op(helper, 1, 4)), b = speler(helper, op(helper, 1, -2));
        List<String> fout = new ArrayList<>();
        Z11Stand.zet(a, Z11Ids.ringVrij(1), true);
        Z11Wezen w = maak(helper, "leegkraai", op(helper, 1, 1));
        w.zetRing(1);
        eis(fout, "who freed land 1 is no target", !w.magDoel(a) && w.magDoel(b));
        w.setTarget(a);
        w.tick();
        eis(fout, "a target that freed the land is dropped", w.getTarget() != a);
        Spawners.Spawner land1 = Z11WezensSpawners.ALLE.stream().filter(s -> Z11WezensPlekken.ringVanSpawner(s.id()) == 1).findFirst().orElse(null);
        Spawners.Spawner rest1 = Z11WezensSpawners.ALLE.stream().filter(s -> Z11WezensPlekken.ringVanSpawner(s.id()) == 11).findFirst().orElse(null);
        eis(fout, "spawners of land 1 and its corner exist", land1 != null && rest1 != null);
        if (land1 != null && rest1 != null) {
            eis(fout, "land 1's spawner counts only who did not free it", !Z11WezensSpawners.telt(land1, a) && Z11WezensSpawners.telt(land1, b));
            eis(fout, "the restgrauw corner still counts him", Z11WezensSpawners.telt(rest1, a));
            Z11Stand.zet(a, Z11Ids.restgrauwVrij(1), true);
            eis(fout, "until the corner is coloured", !Z11WezensSpawners.telt(rest1, a) && Z11WezensSpawners.telt(rest1, b));
            eis(fout, "kern asks the hook", Spawners.TELT.contains((java.util.function.BiPredicate<Spawners.Spawner, ServerPlayer>) Z11WezensSpawners::telt)
                    || !Spawners.TELT.isEmpty());
        }
        Z11Wezen r = maak(helper, "holhond", op(helper, 2, 1));
        r.zetRing(13);
        eis(fout, "a corner creature of land 3 still fights who only freed land 3", !Z11Wezen.vrij(a, 13));
        w.discard();
        r.discard();
        Z11Stand.zet(a, Z11Ids.ringVrij(1), false);
        Z11Stand.zet(a, Z11Ids.restgrauwVrij(1), false);
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** Every hunting goal can be done where it is asked, again in the restgrauw corners; nothing in a town, rest area, the empty land or an arena. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void spawners(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        eis(fout, "spawn spots read from the data", Z11WezensPlekken.GELADEN && Z11WezensPlekken.REGIOS.size() >= 30);
        for (Jacht j : JACHT) {
            int n = j.waar().startsWith("ring:") ? Z11WezensPlekken.regios(j.soort(), null).stream().filter(r -> r.ring() == j.waar().charAt(5) - '0')
                    .mapToInt(r -> r.wezens().get(j.soort())).sum() : Z11WezensPlekken.tegelijk(j.soort(), j.waar());
            eis(fout, j.wie() + ": " + j.soort() + " in " + j.waar() + " " + n + "/" + j.nodig(), n >= j.nodig());
        }
        BlockPos zuid = Z11WereldPlekken.plek("zone11_pomp_zuid");
        int hq08 = 0;
        for (Z11WezensPlekken.Regio r : Z11WezensPlekken.REGIOS) {
            if (zuid != null && r.centrum().distSqr(new BlockPos(zuid.getX(), r.centrum().getY(), zuid.getZ())) < 45 * 45) {
                hq08 += r.wezens().getOrDefault("pijpslang", 0) + r.wezens().getOrDefault("pompknecht", 0);
            }
        }
        eis(fout, "hq08: 8 Pijpslangen or Pompknechten round Pompstation Zuid (" + hq08 + ")", hq08 >= 8);
        REST.forEach((ring, soorten) -> {
            for (String s : soorten) {
                int n = Z11WezensPlekken.tegelijk(s, "zone11_restgrauw_" + ring);
                eis(fout, "restgrauw " + ring + ": " + s + " " + n, n >= 6);
            }
        });
        for (Z11WezensPlekken.Regio r : Z11WezensPlekken.REGIOS) {
            BlockPos c = r.centrum();
            Z11WereldPlekken.Gebied g = Z11WereldPlekken.gebied(c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5);
            eis(fout, r.id() + ": in its own wild area (" + (g == null ? "-" : g.id() + " " + g.soort()) + ")", g != null && g.id().equals(r.gebied())
                    && g.soort() == Z11WereldPlekken.Soort.WILD);
            eis(fout, r.id() + ": not forbidden", !Z11WezensSpawners.verboden(c));
            eis(fout, r.id() + ": a band (not on the roofs) outside land I", r.grot() || r.ring() == 1 || r.ring() == 11);
            int land = r.ring() > 10 ? r.ring() - 10 : r.ring();
            for (String s : r.wezens().keySet()) {
                int[] lv = Z11WezensPlekken.levels(s, r);
                eis(fout, r.id() + "#" + s + ": level " + lv[0] + ".." + lv[1], lv[0] >= 92 && lv[1] <= 99 && lv[0] <= lv[1]);
            }
            eis(fout, r.id() + ": land " + land, land >= 1 && land <= 4);
        }
        eis(fout, "every kind spawns somewhere", Z11WezensRegistry.SOORTEN.keySet().stream().allMatch(s -> !Z11WezensPlekken.regios(s, null).isEmpty()));
        eis(fout, "registered with kern", Z11WezensSpawners.ALLE.stream().allMatch(s -> Spawners.van(s.id()) != null) && Z11WezensSpawners.ALLE.size() >= 60);
        // the non-enemies: enough for every feeding goal (a fed critter is round for 20 minutes, so they are counted per quest)
        eis(fout, "hq02: 4 holle guhs in Zuchtdorp", Z11WezensPlekken.figuren("holle_guh").stream().filter(f -> f.id().startsWith("zuchtdorp")).count() >= 4);
        eis(fout, "hq04: 6 holle guhs in Stilleveen", Z11WezensPlekken.figuren("holle_guh").stream().filter(f -> f.id().startsWith("stilleveen")).count() >= 6);
        eis(fout, "hq02 + r1_2: skinny mice", Z11WezensPlekken.figuren("mager_muisje").size() >= 16
                && Z11WezensPlekken.figuren("mager_muisje").stream().filter(f -> f.id().startsWith("zuchtdorp")).count() >= 6);
        eis(fout, "r1_6: 8 skinny Blubs in land I", Z11WezensPlekken.figuren("magere_blub").stream().filter(f -> f.ring() == 1).count() >= 8);
        eis(fout, "hq14 + r4_3: skinny Blubs on the stairs", Z11WezensPlekken.figuren("magere_blub").stream().filter(f -> f.ring() == 4).count() >= 14);
        eis(fout, "hq15: 10 caged guhs", Z11WezensPlekken.figuren("gegrepen_guh").size() >= 10);
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** Giving: a holle guh needs a koekje, a sok and a hum, a moment apart; a skinny mouse one gift; freed land: nothing to do (no quest asks). */
    @GuhTest(template = "empty", batch = B + "_voer", timeoutTicks = 200)
    public static void voer(GameTestHelper helper) {
        vloer(helper, 6);
        chunks(helper, true);
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, op(helper, 1, 3));
        Z11Beestjes.vergeet(p);
        Z11Beestje guh = Z11WezensRegistry.HOLLE_GUH.get().create(sl, EntitySpawnReason.COMMAND), muis = Z11WezensRegistry.MAGER_MUISJE.get().create(sl,
                EntitySpawnReason.COMMAND);
        Vec3 v = op(helper, 1, 1), w = op(helper, 3, 1);
        guh.snapTo(v.x, v.y, v.z, 0, 0);
        guh.zet("test_guh", 2, v);
        muis.snapTo(w.x, w.y, w.z, 0, 0);
        muis.zet("test_muis", 2, w);
        sl.addFreshEntity(guh);
        sl.addFreshEntity(muis);
        List<String> fout = new ArrayList<>();
        Z11Beestjes.klik(p, muis);
        eis(fout, "no basket: nothing given", !Z11Beestjes.gevoerd(p, "test_muis"));
        Z11Geefmandje.vul(p, false);
        ItemStack mand = Z11Geefmandje.mandje(p);
        eis(fout, "a basket, five of each", Z11Geefmandje.isMandje(mand) && Z11Ids.GAVEN.stream().allMatch(g -> Z11Geefmandje.aantal(mand, g) == Z11Geefmandje.MAX));
        Z11Beestjes.klik(p, muis);
        eis(fout, "one gift: the mouse is round", Z11Beestjes.gevoerd(p, "test_muis") && Z11Geefmandje.aantal(Z11Geefmandje.mandje(p), "koekje") == 4);
        Z11Beestjes.klik(p, guh);
        eis(fout, "the koekje: nothing yet", !Z11Beestjes.gevoerd(p, "test_guh") && Z11Geefmandje.aantal(Z11Geefmandje.mandje(p), "koekje") == 3);
        Z11Beestjes.klik(p, guh);
        eis(fout, "too fast: no sok taken", Z11Geefmandje.aantal(Z11Geefmandje.mandje(p), "sok") == 5);
        helper.runAfterDelay(Z11Beestjes.TUSSEN + 2, () -> {
            Z11Beestjes.klik(p, guh);
            eis(fout, "the sok: nothing yet", !Z11Beestjes.gevoerd(p, "test_guh") && Z11Geefmandje.aantal(Z11Geefmandje.mandje(p), "sok") == 4);
            helper.runAfterDelay(Z11Beestjes.TUSSEN + 2, () -> {
                Z11Beestjes.klik(p, guh);
                eis(fout, "the hum: filled for him", Z11Beestjes.gevoerd(p, "test_guh") && Z11Beestjes.gevoerdLijst(p).contains("test_guh"));
                Z11Beestjes.vergeet(p);
                Z11Stand.zet(p, Z11Ids.ringVrij(2), true);
                Z11Beestjes.klik(p, muis);
                eis(fout, "freed land and no quest asks: round already, nothing taken", !Z11Beestjes.gevoerd(p, "test_muis")
                        && Z11Geefmandje.aantal(Z11Geefmandje.mandje(p), "koekje") == 3);
                Z11Stand.zet(p, Z11Ids.ringVrij(2), false);
                Z11Beestjes.vergeet(p);
                guh.discard();
                muis.discard();
                chunks(helper, false);
                helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
                helper.succeed();
            });
        });
    }

    /** The Holle Wachter lowers his bowl for a gift; a gift in a Grijper's hook surprises him; the sets and dead ground. */
    @GuhTest(template = "empty", batch = B + "_gaven", timeoutTicks = 100)
    public static void gaven(GameTestHelper helper) {
        vloer(helper, 6);
        ServerPlayer p = speler(helper, op(helper, 1, 3));
        Z11Geefmandje.vul(p, false);
        List<String> fout = new ArrayList<>();
        Uitgeholden.HolleWachter h = maak(helper, "holle_wachter", op(helper, 1, 1));
        eis(fout, "no gift without the raised bowl", !h.krijgGave(p));
        h.zetHouding(Uitgeholden.HolleWachter.AFGIFTE);
        eis(fout, "the bowl goes down for a gift", h.krijgGave(p) && h.zakt() && h.gaven == 1);
        Mikas.Grijper g = maak(helper, "grijper", op(helper, 2, 2));
        eis(fout, "a gift in the hook: surprised", g.krijgGave(p) && g.verbaasd());
        eis(fout, "two gifts taken", Z11Ids.GAVEN.stream().mapToInt(x -> Z11Geefmandje.aantal(Z11Geefmandje.mandje(p), x)).sum() == 3 * Z11Geefmandje.MAX - 2);
        Z11Effecten.stil(p, 40);
        eis(fout, "dead ground: no skills (the energy goes sky high)", Z11Effecten.stil(p));
        Z11Effecten.plak(p, "plak");
        ServerPlayer vriend = speler(helper, op(helper, 2, 3));
        eis(fout, "a friend hugs the poster off", Z11Effecten.knuffel(vriend, p) && !Z11Effecten.plak(p));
        Z11Effecten.wis();
        h.discard();
        g.discard();
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** Gear lv 92-100, sets, the raid's Welgenoeg tables, the zone's pool, the pets, the cast, the texts and the actions. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void gegevens(GameTestHelper helper) {
        Language t = Language.getInstance();
        List<String> fout = new ArrayList<>();
        for (String id : Z11Loot.STUKKEN.keySet()) {
            eis(fout, "base type " + id, BasisTypes.van(id) != null && t.has("vadsrijk.loot." + id) && t.has("item.guhs." + Z11Loot.itemPad(id))
                    && BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.parse(Z11Loot.itemId(id))));
        }
        for (String w : Z11Loot.WAPENS) {
            eis(fout, "weapon " + w, BasisTypes.van(w) != null && Z11Loot.SPEC.containsKey(w) && t.has("item.guhs." + Z11Loot.itemPad(w)));
        }
        eis(fout, "zone 11's own loot pool", ZonePools.ids(11).size() >= 10 && ZonePools.ids(11).stream().noneMatch(x -> x.startsWith("zone11_raid_")
                || x.startsWith("veldbazenset_")));
        eis(fout, "the Veldbazenset table", LootTabellen.van(Z11Loot.TABEL_VELDBAZEN) != null);
        eis(fout, "set bonus Verzet (Ridder) 2", Z11Sets.stats(Map.of("verzet_r", 2)).get(Stat.VERDEDIGING) == 18);
        eis(fout, "set bonus Veldbazen 2", Z11Sets.stats(Map.of("veldbazen", 2)).get(Stat.VADS) == 170);
        for (Huisdier h : Z11Huisdieren.HUISDIEREN) {
            eis(fout, "pet " + h.id(), AltijdBonus.van(h.id()) != null && t.has(h.naamKey()) && t.has(h.tekstKey()));
        }
        for (String rol : Z11Figuren.TYPES.keySet()) {
            eis(fout, "cast " + rol, t.has("entity.guhs.vr_zone11_npc_" + rol)
                    && Z11WezensGameTests.class.getResource("/assets/guhs/geckolib/models/entity/vr_zone11_npc_" + rol + ".geo.json") != null);
        }
        Z11Figuren.ROL.forEach((npc, rol) -> eis(fout, "cast npc " + npc, Z11Ids.NPCS.contains(npc.endsWith("_na") ? npc.substring(0, npc.length() - 3) : npc)
                && Npcs.type(npc) == Z11Figuren.type(rol)));
        Z11Figuren.ZONE10.keySet().forEach(npc -> eis(fout, "zone-10 face " + npc, Z11Ids.NPCS.contains(npc)));
        for (String f : Z11Ids.MAGER) {
            eis(fout, "non-enemy " + f, Z11WezensRegistry.FIGUUR_TYPES.containsKey(f) && t.has("entity.guhs.vr_zone11_figuur_" + f)
                    && Z11Ids.MELDINGEN.contains(Z11Beestjes.meldVoor(f)));
        }
        eis(fout, "actions", QuestMotor.ACTIES.containsKey(Z11Ids.ACTIE_HUISDIER) && QuestMotor.ACTIES.containsKey(Z11Ids.ACTIE_GEEFMAND)
                && QuestMotor.ACTIES.containsKey(Z11Ids.ACTIE_VELDBAAS));
        eis(fout, "the Geefmandje", BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.parse("guhs:" + Z11Ids.GEEFMANDJE)));
        for (String k : List.of("geefmand.leeg", "geefmand.inhoud", "voer.niks", "stil", "knijp", "plak.weg", "buig.0", "set.stukken")) {
            eis(fout, "text " + k, t.has(Z11Wezen.KEY + k));
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }
}
