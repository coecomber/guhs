package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.economie.RijdierSoort;
import nl.juiced.guhs.feature.vadsrijk.economie.Rijdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Haken;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcApi;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Uiterlijk;
import nl.juiced.guhs.feature.vadsrijk.rijdier.Vahoegje;
import nl.juiced.guhs.feature.vadsrijk.rijdier.VahoegjeGroei;
import nl.juiced.guhs.feature.vadsrijk.zone11.Z11Ids;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone 11 finale: the rules of the solo finale, the scenes and Vahoegje's end form. Run: {@code runGameTestServer -Pgt=Z11FinaleGameTests,Z11Contract}.
 * Each test's copy has its own test slot next to the test ({@link Z11Finale#testPlek}); its blocks are not built in a test (the shape is checked by numbers).
 */
public class Z11FinaleGameTests {
    private static final String BATCH = "zone11finale";

    private static ServerPlayer speler(GameTestHelper helper, Vec3 waar) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        p.snapTo(waar.x, waar.y, waar.z);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    private static void laad(ServerLevel sl, BlockPos c, int r, boolean aan) {
        for (int cx = (c.getX() - r) >> 4; cx <= (c.getX() + r) >> 4; cx++) {
            for (int cz = (c.getZ() - r) >> 4; cz <= (c.getZ() + r) >> 4; cz++) {
                sl.setChunkForced(cx, cz, aan);
            }
        }
    }

    private static void vloer(ServerLevel sl, Vec3 c, int r) {
        BlockPos b = BlockPos.containing(c);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(b.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
            }
        }
    }

    /** The copy next to the test: the middle 80 blocks east of the structure (cleaned up with {@link #weg}). */
    private static BlockPos hier(GameTestHelper helper, ServerPlayer p) {
        BlockPos a = helper.absolutePos(new BlockPos(1, 2, 1)).offset(90, 0, 0);
        Z11Finale.testPlek(p, a);
        laad(helper.getLevel(), a, 80, true);
        return a;
    }

    private static void weg(GameTestHelper helper, ServerPlayer p) {
        ServerLevel sl = helper.getLevel();
        Z11Finale.Sessie s = Z11Finale.sessie(p);
        if (s != null) {
            Z11Finale.stop(sl, s);
        }
        Z11FinaleScenes.ruimOp(sl, p.getUUID());
        Integer slot = Z11Finale.TEST_SLOT.get(p.getUUID());
        if (slot != null) {
            laad(sl, Z11Finale.TEST_ANKER.get(slot), 80, false);
        }
        Z11Finale.testWeg(p);
    }

    /** In the copy and down at the bottom, the arrival scene skipped: the fight runs. */
    private static Z11FinaleKeizer inGevecht(GameTestHelper helper, ServerPlayer p, BlockPos a) {
        String voor = "in=" + Z11Finale.in(p) + " slot=" + Z11Finale.TEST_SLOT.get(p.getUUID()) + " vrij=" + Z11Finale.vrijSlot(p) + " sessies="
                + Z11Finale.SESSIES.values().stream().map(x -> x.slot + "/" + x.stand).toList() + " klaar=" + Z11FinaleData.klaar(p);
        helper.assertTrue(Z11Finale.start(p, false), "the finale starts (" + voor + ")");
        Z11Finale.Sessie s = Z11Finale.sessie(p);
        helper.assertTrue(s != null && s.slot >= 100 && s.stand == Z11Finale.Stand.AANKOMST, "a slot, arriving on the balcony");
        Vec3 bodem = Z11FinaleKom.lokaal(s.slot, 0, 0, -20);
        vloer(helper.getLevel(), bodem, 3);
        p.snapTo(bodem.x, bodem.y, bodem.z);
        Z11Finale.aankomst(p, s);
        Z11FinaleScenes.sla(p);
        Z11FinaleKeizer k = Z11Finale.keizer(p);
        helper.assertTrue(k != null && k.actief && s.stand == Z11Finale.Stand.GEVECHT, "the Keizer fights after the arrival scene");
        return k;
    }

    // ---- numbers ------------------------------------------------------------------------------------------------------------------

    @GuhTest(template = "empty", batch = BATCH + "_maten")
    public static void maten(GameTestHelper helper) {
        helper.assertTrue(Z11FinaleKom.hoogte(0) == 0 && Z11FinaleKom.hoogte(Z11FinaleKom.VLOER_R) == 0 && Z11FinaleKom.hoogte(Z11FinaleKom.KOM_R) == Z11FinaleKom.DIEP
                && 2 * Z11FinaleKom.KOM_R == 240 && Z11FinaleKom.DIEP == 80, "the Schaal: 240 wide, 80 deep, a flat floor");
        // halve stapjes: walking along the spiral (the inner edge, radius 6, the steepest) never steps more than half a block
        double stap = 1.0 / Z11FinaleKom.TREDE_BINNEN;
        for (double th = Z11FinaleKom.BEGIN; th + stap <= Z11FinaleKom.EIND; th += stap) {
            double a = Z11FinaleKom.half(Z11FinaleKom.trede(th)), b = Z11FinaleKom.half(Z11FinaleKom.trede(th + stap));
            helper.assertTrue(Math.abs(a - b) <= 0.5 + 1e-9, "spiral: half steps (" + a + " -> " + b + ")");
        }
        helper.assertTrue(Math.abs(Z11FinaleKom.trede(Z11FinaleKom.BEGIN) - Z11FinaleKom.TOP) < 1e-6 && Math.abs(Z11FinaleKom.trede(Z11FinaleKom.EIND) - Z11FinaleKom.ONDER) < 1e-6,
                "the spiral runs from the balcony down to the ramp");
        helper.assertTrue(Z11FinaleKom.HELLING_Z1 - Z11FinaleKom.HELLING_Z0 == 2 * Z11FinaleKom.ONDER && Z11FinaleKom.HELLING_Z1 <= -Z11FinaleKom.VLOER_R + 1,
                "the ramp: half a block per block, down onto the floor");
        for (int i = 0; i < Z11FinalePlekken.SLOTS; i++) {
            int[] m = Z11FinalePlekken.slot(i);
            helper.assertTrue(Z11FinalePlekken.in(m[0] - Z11FinaleKom.RAND_R, 100, m[1] - Z11FinaleKom.RAND_R) && Z11FinalePlekken.in(m[0] + Z11FinaleKom.RAND_R, 100, m[1] + Z11FinaleKom.RAND_R),
                    "slot " + i + ": the whole copy inside the pocket");
            helper.assertTrue(2 * (Z11FinaleKom.RAND_R + 10) <= Z11FinalePlekken.VAK, "copies never touch");
        }
        for (int i = 0; i < 4; i++) {
            helper.assertTrue(Z11FinaleKom.KRAAN_R < Z11FinaleKom.VLOER_R && Z11FinaleKom.SPIEGEL_R < Z11FinaleKom.VLOER_R && Z11FinaleKom.WARM_R < Z11FinaleKom.VLOER_R,
                    "valves, mirrors and warm spots on the floor");
        }
        helper.assertTrue(Z11Ids.FINALE_FASEN.size() == 4 && VahoegjeGroei.AVONDROZE.equals(Z11Ids.VAHOEGJE_B) && Z11Ids.VLAG_KEIZER.equals(Vahoegje.VLAG_KEIZER),
                "four phases, the B look's id, keizer_verslagen = Vahoegje.VLAG_KEIZER");
        helper.assertTrue(Z11Finale.HQ17.equals("zone11_hq17_lege_schaal") && Z11Finale.HQ18.equals("zone11_hq18_thuis"), "hq17, hq18");
        helper.succeed();
    }

    /** Every text this slice uses is in nl_nl and en_us (and the same Dutch), no long dash. */
    @GuhTest(template = "empty", batch = BATCH + "_teksten")
    public static void teksten(GameTestHelper helper) {
        JsonObject nl = lees("nl_nl"), en = lees("en_us");
        List<String> keys = new ArrayList<>();
        String t = Z11Finale.T;
        for (var e : Z11FinaleScenes.REGELS.entrySet()) {
            keys.add(t + "scene." + e.getKey() + ".titel");
            for (int i = 0; i < e.getValue(); i++) {
                keys.add(t + "scene." + e.getKey() + "." + i);
            }
        }
        for (int i = 0; i < Z11FinaleScenes.AFTITELING_REGELS; i++) {
            keys.add(t + "aftiteling." + i);
        }
        for (String f : Z11Ids.FINALE_FASEN) {
            keys.add(t + "fase." + f);
            keys.add(t + "fase." + f + ".onder");
        }
        for (int i = 1; i <= 4; i++) {
            keys.add(t + "keizer.zegt." + i);
        }
        for (String o : Z11FinaleData.OPTIES) {
            keys.add(t + "optie." + o + ".aan");
            keys.add(t + "optie." + o + ".uit");
        }
        keys.addAll(List.of(t + "keizer", t + "plat", t + "steuntje", t + "niks_te_pakken", t + "pootje.hint.1", t + "pootje.hint.2", t + "pootje.hint.3",
                t + "katje.zegt", t + "paneel.eilanden", t + "paneel.vasteland", t + "paneel.rijden", t + "kaart.titel", "entity.guhs.vr_zone11_finale_keizer",
                "vadsrijk.rijdier.vacht.vahoegje.avondroze_vahoegje", "vadsrijk.rijdier.bron.api.zone11_avondroze", "vadsrijk.uhud.deel.zone11finale"));
        for (String k : keys) {
            helper.assertTrue(nl.has(k) && en.has(k), "text " + k);
            String v = nl.get(k).getAsString();
            helper.assertTrue(v.equals(en.get(k).getAsString()) && !v.contains("—") && !v.contains("–"), "Dutch in both, no long dash: " + k);
        }
        helper.assertTrue(nl.get(t + "katje.zegt").getAsString().equals("...nog eentje?"), "the kitten only says ...nog eentje?");
        helper.succeed();
    }

    private static JsonObject lees(String taal) {
        try (InputStream in = Z11FinaleGameTests.class.getResourceAsStream("/assets/guhs/lang/" + taal + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    // ---- the fight ----------------------------------------------------------------------------------------------------------------

    /** De Greep: the bar waits at 70 % until the four valves are closed (holding one for 3 s); then Het Oog, four pink hits, De Lege Maag. */
    @GuhTest(template = "empty", batch = BATCH + "_gevecht", timeoutTicks = 400)
    public static void greepOogMaag(GameTestHelper helper) {
        // (every step is scheduled from here: scheduling inside a scheduled step can run that step twice)
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        BlockPos a = hier(helper, p);
        Z11FinaleKeizer[] kh = new Z11FinaleKeizer[1];
        Z11FinaleDing[] kraanH = new Z11FinaleDing[1];
        int h0 = 11, h1 = h0 + Z11FinaleKeizer.KRAAN_TICKS + 10;
        helper.runAfterDelay(10, () -> {
            p.snapTo(a.getX() + 0.5, a.getY(), a.getZ() + 0.5);
            Z11FinaleKeizer k = inGevecht(helper, p, a);
            kh[0] = k;
            helper.assertTrue(k.faseNu() == 1 && k.mobLevel() >= 90, "fase 1, his level from the player (no level penalty)");
            k.krijgSchade(k.maxVads() * 3, p);
            helper.assertTrue(k.vads() >= k.maxVads() * 0.70 - 1, "De Greep: the bar waits at 70 % for the valves");
            k.dicht[1] = k.dicht[2] = k.dicht[3] = true;
            Z11FinaleDing kraan = k.dingen(sl, Z11FinaleDing.KRAAN)[0];
            helper.assertTrue(kraan != null, "four valves stand");
            kraanH[0] = kraan;
            Vec3 v = kraan.position().add(1.5, 0, 0);
            vloer(sl, v, 2);
            p.snapTo(v.x, v.y, v.z);
        });
        for (int t = h0; t <= h1; t++) {
            helper.runAfterDelay(t, () -> {
                if (kraanH[0] != null) {
                    kraanH[0].vast.put(p.getUUID(), sl.getGameTime());
                }
                Spelers.data(p).vads = Spelers.maxVads(p);
            });
        }
        helper.runAfterDelay(h1 + 10, () -> {
            Z11FinaleKeizer k = kh[0];
            helper.assertTrue(k.grepen >= 1, "while you turn, that hose strikes at you");
            helper.assertTrue(k.faseNu() == 2 && k.vads() <= k.maxVads() * 0.70 + 1, "all four closed: Het Oog, the bar at 70 % (fase " + k.faseNu() + ")");
            Z11FinaleDing[] l = k.dingen(sl, Z11FinaleDing.LANTAARN), s = k.dingen(sl, Z11FinaleDing.SPIEGEL);
            for (int i = 0; i < 4; i++) {
                k.klikOog(sl, s[i], p);   // a dark mirror does nothing but turn
                k.klikOog(sl, l[i], p);
                helper.assertTrue(k.lantaarnAan[i], "a lantern lights with a click");
                for (int n = 0; n < 8 && k.richting[i] != k.goed(i); n++) {
                    k.klikOog(sl, s[i], p);
                }
                helper.assertTrue(k.richting[i] == k.goed(i), "the mirror turns to the Oog");
            }
        });
        helper.runAfterDelay(h1 + 30, () -> {
            Z11FinaleKeizer k = kh[0];
            Spelers.data(p).vads = Spelers.maxVads(p);
            helper.assertTrue(k.treffers == 4 && k.faseNu() == 3, "four pink hits: De Lege Maag (treffers " + k.treffers + ", fase " + k.faseNu() + ")");
            helper.assertTrue(k.vads() <= k.maxVads() * 0.40 + 1, "the bar at 40 %");
            int gaven = k.gaven;
            k.warm[0] = 0.3f;
            k.klikMaag(sl, k.dingen(sl, Z11FinaleDing.WARMTE)[0], p);
            helper.assertTrue(k.warm[0] == 1 && k.gaven == gaven - 1, "a gift relights a warm spot");
            k.gaven = 0;
            k.klikMaag(sl, sl.getEntity(k.mand) instanceof Z11FinaleDing m ? m : null, p);
            helper.assertTrue(k.gaven == Z11FinaleKeizer.GAVEN, "Vahoegje's basket fills your gifts");
            k.krijgSchade(k.maxVads() * 5, p);
            helper.assertTrue(k.vads() >= k.maxVads() * 0.10 - 1, "never under 10 %");
        });
        helper.runAfterDelay(h1 + 50, () -> {
            Z11FinaleKeizer k = kh[0];
            helper.assertTrue(k.faseNu() == 4, "at 10 %: Het Laatste Pootje");
            double voor = k.vads();
            k.krijgSchade(1000, p);
            helper.assertTrue(k.vads() == voor, "fase 4: er valt niks meer te pakken");
            weg(helper, p);
            helper.succeed();
        });
    }

    /** A faint: the phase again from its border, the count per phase; three = Vahoegje's steuntje (and it can be switched off). */
    @GuhTest(template = "empty", batch = BATCH + "_plat", timeoutTicks = 200)
    public static void platEnSteuntje(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        BlockPos a = hier(helper, p);
        helper.runAfterDelay(10, () -> {
            p.snapTo(a.getX() + 0.5, a.getY(), a.getZ() + 0.5);
            Z11FinaleKeizer k = inGevecht(helper, p, a);
            k.naarFase(sl, 2);
            k.treffers = 2;
            k.krijgSchade(k.maxVads() * 0.1, p);
            for (int i = 1; i <= 3; i++) {
                Z11Finale.flauw(p);
                helper.assertTrue(Z11FinaleData.plat(p, 2) == i && k.faseNu() == 2 && k.treffers == 0 && Math.abs(k.vads() - k.maxVads() * 0.70) < 1,
                        "plat " + i + ": fase 2 again, from 70 %, no hits");
            }
            helper.assertTrue(Z11FinaleData.steuntje(p, 2) && !Z11FinaleData.steuntje(p, 1), "three in one phase: Vahoegje helps (only in that phase)");
            helper.assertTrue(k.tg(40) == 60, "steuntje: telegraphs 50 % longer");
            helper.assertTrue(Z11Finale.checkpoint(p) != null && Z11FinaleKom.inArena(Z11Finale.sessie(p).slot, Z11Finale.checkpoint(p).getX(), Z11Finale.checkpoint(p).getZ()),
                    "you wake on the rim of the floor");
            Z11FinaleData.wissel(p, "steuntje");
            helper.assertTrue(!Z11FinaleData.steuntje(p, 2) && k.tg(40) == 40, "steuntje can be switched off");
            Z11FinaleData.wissel(p, "steuntje");
            helper.assertTrue(Z11FinaleData.fase(p) == 2, "the phase you reached is remembered (a logout starts there again)");
            weg(helper, p);
            helper.succeed();
        });
    }

    /** The gift: a weapon helps nothing, an empty hand gives; the quest hooks, the scenes, the flags, Vahoegje grown, out onto the balcony. */
    @GuhTest(template = "empty", batch = BATCH + "_gave", timeoutTicks = 200)
    public static void gaveEnScenes(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        BlockPos a = hier(helper, p);
        List<String> melds = new ArrayList<>(), verslagen = new ArrayList<>(), gebieden = new ArrayList<>();
        NpcApi.MeldHaak m = (q, soort, waarde) -> melds.add(soort + ":" + waarde);
        java.util.function.Consumer<Haken.Verslagen> v = x -> verslagen.add(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(x.mob().getType()).getPath());
        java.util.function.BiConsumer<ServerPlayer, String> g = (q, id) -> gebieden.add(id);
        NpcApi.MELD.add(m);
        Haken.VERSLAGEN.add(v);
        Haken.GEBIED_BETREDEN.add(g);
        helper.runAfterDelay(10, () -> {
            try {
                p.snapTo(a.getX() + 0.5, a.getY(), a.getZ() + 0.5);
                Z11FinaleKeizer k = inGevecht(helper, p, a);
                helper.assertTrue(gebieden.contains(Z11Ids.SCHAAL), "down at the bottom = area zone11_schaal (hq17 goal 1)");
                k.naarFase(sl, 4);
                p.getInventory().setItem(p.getInventory().getSelectedSlot(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
                Z11Finale.probeerGeven(p, k);
                helper.assertTrue(Z11Finale.sessie(p).stand == Z11Finale.Stand.GEVECHT, "a weapon in your hand helps nothing");
                p.getInventory().setItem(p.getInventory().getSelectedSlot(), net.minecraft.world.item.ItemStack.EMPTY);
                Z11Finale.probeerGeven(p, k);
                helper.assertTrue(verslagen.contains("vr_zone11_finale_keizer") && melds.contains("zone11:koek"), "given: the Keizer counts (goal 2), meld koek (goal 3)");
                helper.assertTrue(k.isRemoved() && Z11FinaleScenes.bezig(p), "the fight is over, scene hapje runs");
                for (int i = 0; i < 4 && Z11FinaleScenes.bezig(p); i++) {
                    Z11FinaleScenes.sla(p);
                }
                helper.assertTrue(melds.contains("zone11:wie_wil_er_nog") && melds.contains("zone11:finale_klaar"), "melds wie_wil_er_nog and finale_klaar");
                helper.assertTrue(Z11FinaleScenes.GESPEELD.containsAll(List.of("hapje", "wie_wil_er_nog", "het_oog", "klein_katje")), "the four scenes");
                helper.assertTrue(Questlog.vlag(p, Z11Ids.VLAG_KEIZER) && Questlog.vlag(p, Z11Ids.VLAG_SCHAAL_VOL) && Vahoegje.keizer(p)
                        && Rijdieren.heeft(p, RijdierSoort.VAHOEGJE), "keizer_verslagen + zone11_schaal_vol, Vahoegje rideable");
                helper.assertTrue(Z11FinaleData.klaar(p) && !Z11Finale.in(p), "finished, out of the copy");
                // a replay: no melds, no flags (they are on already), but the fight again
                melds.clear();
                verslagen.clear();
                helper.assertTrue(Z11Finale.start(p, true), "a replay once you finished");
                Z11Finale.Sessie s = Z11Finale.sessie(p);
                helper.assertTrue(s.opnieuw, "it is a replay");
                Z11Finale.stop(sl, s);
                helper.assertTrue(melds.isEmpty(), "a replay melds nothing");
                weg(helper, p);
                helper.succeed();
            } finally {
                NpcApi.MELD.remove(m);
                Haken.VERSLAGEN.remove(v);
                Haken.GEBIED_BETREDEN.remove(g);
            }
        });
    }

    /** After the finale in the world: vahoegje_groot and at once vleugels (melds), with your feathers; then Avondroze Vahoegje as B. */
    @GuhTest(template = "empty", batch = BATCH + "_vleugels", timeoutTicks = 100)
    public static void vleugelsEnAvondroze(GameTestHelper helper) {
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        List<String> melds = new ArrayList<>();
        NpcApi.MeldHaak m = (q, soort, waarde) -> melds.add(soort + ":" + waarde);
        NpcApi.MELD.add(m);
        try {
            Z11FinaleScenes.naFinale(p, true);
            helper.assertTrue(!Z11FinaleScenes.bezig(p), "no wings before the Keizer");
            Z11FinaleScenes.vlaggen(p);
            Z11FinaleScenes.naFinale(p, true);
            helper.assertTrue(Z11FinaleScenes.bezig(p), "vahoegje_groot runs");
            Z11FinaleScenes.sla(p);
            helper.assertTrue(Z11FinaleScenes.bezig(p) && Z11FinaleScenes.LOOPT.get(p.getUUID()).id().equals("vleugels"), "and at once its own scene vleugels");
            var stand = Z11FinaleScenes.vleugelStand(p);
            helper.assertTrue(stand.getListOrEmpty("zones").size() == 11 && stand.getIntOr("nVast", 0) == 6, "eleven feathers; the mainland = zones 6-11 (Het Piep Paradijs not)");
            Z11FinaleScenes.sla(p);
            helper.assertTrue(melds.contains("zone11:vahoegje") && melds.contains("zone11:vleugels") && Z11FinaleData.gezien(p, "vleugels"), "melds vahoegje, vleugels");
            Z11FinaleScenes.ruimOp(helper.getLevel(), p.getUUID());
            VahoegjeGroei.eindvorm();
            helper.assertTrue(Uiterlijk.heeftEigenModel(RijdierSoort.VAHOEGJE, VahoegjeGroei.AVONDROZE) && Uiterlijk.zit(RijdierSoort.VAHOEGJE, "") != null,
                    "B Avondroze has its own model; the new A model its seat");
            helper.assertTrue(!VahoegjeGroei.heeftAvondroze(p) && VahoegjeGroei.geefAvondroze(p) && VahoegjeGroei.heeftAvondroze(p), "Avondroze Vahoegje is earned");
            helper.succeed();
        } finally {
            NpcApi.MELD.remove(m);
        }
    }

    /** The handshake with verhaal's real quests: hq17 (raid_klaar, Krabbel, our finale_klaar, Krabbel) and hq18 (vahoegje, vleugels, ...). */
    @GuhTest(template = "empty", batch = BATCH + "_quests", timeoutTicks = 200)
    public static void handdrukHq17Hq18(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));
        BlockPos a = hier(helper, p);
        helper.runAfterDelay(10, () -> {
            nl.juiced.guhs.feature.vadsrijk.npc.Quest q17 = nl.juiced.guhs.feature.vadsrijk.npc.Quests.van(Z11Finale.HQ17);
            nl.juiced.guhs.feature.vadsrijk.npc.Quest q18 = nl.juiced.guhs.feature.vadsrijk.npc.Quests.van(Z11Finale.HQ18);
            helper.assertTrue(q17 != null && q18 != null, "verhaal's hq17 and hq18 exist");
            Questlog.neemAan(p, q17);
            helper.assertTrue(!Z11Finale.magNaarBeneden(p), "not down before the raid and Krabbel");
            NpcApi.meld(p, Z11Ids.MELD, "raid_klaar");
            Questlog.tel(p, nl.juiced.guhs.feature.vadsrijk.npc.Quest.Doel.Type.PRAAT, d -> d.doel().equals("zone11_krabbel"), 1);
            helper.assertTrue(Questlog.doelKlaar(p, q17, 0) && Questlog.doelKlaar(p, q17, 1) && Z11Finale.magNaarBeneden(p), "raid + Krabbel: down you go");
            p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(nl.juiced.guhs.Guhs.id(Z11Ids.PLUISKOEK))));
            p.snapTo(a.getX() + 0.5, a.getY(), a.getZ() + 0.5);
            Z11FinaleKeizer k = inGevecht(helper, p, a);
            k.naarFase(sl, 4);
            Z11Finale.koekInHand(p);
            helper.assertTrue(p.getMainHandItem().getItem().toString().contains("pluiskoek") || p.getMainHandItem().is(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(nl.juiced.guhs.Guhs.id(Z11Ids.PLUISKOEK))),
                    "fase 4: the pluiskoek in your hand");
            Z11Finale.probeerGeven(p, k);
            for (int i = 0; i < 4 && Z11FinaleScenes.bezig(p); i++) {
                Z11FinaleScenes.sla(p);
            }
            boolean koek = false;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                koek |= p.getInventory().getItem(i).is(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(nl.juiced.guhs.Guhs.id(Z11Ids.PLUISKOEK)));
            }
            helper.assertTrue(!koek, "the koek left the bag (he ran off with it)");
            helper.assertTrue(Questlog.doelKlaar(p, q17, 2), "hq17 goal 2: our meld finale_klaar");
            Questlog.neemAan(p, q18);
            Z11FinaleScenes.vahoegjeActie(p);
            helper.assertTrue(Z11FinaleScenes.bezig(p), "zone11_finale:vahoegje plays vahoegje_groot");
            Z11FinaleScenes.sla(p);
            Z11FinaleScenes.sla(p);
            helper.assertTrue(Questlog.doelKlaar(p, q18, 0) && Questlog.doelKlaar(p, q18, 1), "hq18 goals 0 and 1: vahoegje, vleugels");
            Z11FinaleScenes.bloeiwegenActie(p);
            Z11FinaleScenes.sla(p);
            helper.assertTrue(Questlog.doelKlaar(p, q18, 3), "hq18 goal 3: bloeiwegen");
            Z11FinaleScenes.ruimOp(sl, p.getUUID());
            weg(helper, p);
            helper.succeed();
        });
    }

    /** Per viewer: the head in the world only for who has not satisfied him; the kitten on Knuffelkamp only for who finished. */
    @GuhTest(template = "empty", batch = BATCH + "_wereld", timeoutTicks = 60)
    public static void kopEnKatje(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Vec3 c = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        ServerPlayer p = speler(helper, c);
        Z11Figuur kop = Z11Figuur.zet(sl, Z11Figuur.KOP, c, 0, "adem");
        Z11Figuur katje = Z11Figuur.zet(sl, Z11Figuur.KATJE, c, 0, "zit");
        helper.assertTrue(kop != null && katje != null, "the figures exist");
        kop.kijker = q -> !Questlog.vlag(q, Z11Ids.VLAG_KEIZER);
        katje.kijker = Z11FinaleWereld::katjeVoor;
        helper.assertTrue(kop.broadcastToPlayer(p) && !katje.broadcastToPlayer(p), "before: the head, no kitten");
        Z11FinaleScenes.vlaggen(p);
        Questlog.zetVlag(p, Z11Ids.VLAG_KLAAR, true);
        helper.assertTrue(!kop.broadcastToPlayer(p) && katje.broadcastToPlayer(p), "after: no head, the kitten");
        kop.discard();
        katje.discard();
        helper.succeed();
    }
}
