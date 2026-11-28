package nl.juiced.guhs.feature.vadsrijk.zone7.stad;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;
import nl.juiced.guhs.feature.verhaal.Praat;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Z7-STAD (few, focused): (1) the ward map matches the city plan at known spots, the contract's actions are registered, every
 * spot the slice uses exists and the texts are there; (2) the quest actions set the per-player state (half per ward, vol, the
 * flags) and the bridge scene ends in its meld; (3) all five ward puzzles are solvable through the real input, a mistake explains
 * and does not solve; (4) the tram's trip math (smooth, ends where it should) and stop angles.
 * Run: {@code runGameTestServer -Pgt=Z7StadGameTests}.
 */
public class Z7StadGameTests {
    private static final String B = "vw_z7stad";

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        p.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        Spelers.data(p).extra.remove(StadData.SLICE);
        return p;
    }

    private static void weg(GameTestHelper helper, ServerPlayer p) {
        StadPuzzels.vergeet(p);
        Praat.vergeet(p);
        helper.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
    }

    private static int wijk(String spot) {
        BlockPos b = Z7WereldPlekken.plek(spot);
        return b == null ? -99 : Z7Wijken.wijk(b.getX() + 0.5, b.getZ() + 0.5);
    }

    @GuhTest(template = "empty", batch = B)
    public static void wijkenActiesEnTeksten(GameTestHelper helper) {
        helper.assertTrue(wijk("gieterij") == Z7Wijken.AMBACHT, "gieterij in the Ambachtswijk: " + wijk("gieterij"));
        helper.assertTrue(wijk("academie") == Z7Wijken.UITVINDER, "academie in the Uitvinderswijk: " + wijk("academie"));
        helper.assertTrue(wijk("raderstation") == Z7Wijken.STATION, "raderstation in the Stationswijk: " + wijk("raderstation"));
        helper.assertTrue(wijk("binnenhaven") == Z7Wijken.HAVEN, "binnenhaven in the Havenwijk: " + wijk("binnenhaven"));
        helper.assertTrue(wijk("centrale_plein") == Z7Wijken.CENTRALE, "the Centrale plein: " + wijk("centrale_plein"));
        helper.assertTrue(wijk("stadhuis") == Z7Wijken.HOEDEN, "stadhuis in the Hoedenkwartier: " + wijk("stadhuis"));
        helper.assertTrue(wijk("knabbelhoeve") == Z7Wijken.PLATTELAND, "knabbelhoeve on the platteland: " + wijk("knabbelhoeve"));
        helper.assertTrue(wijk("anker_raderkade_2") == Z7Wijken.HAVEN, "the Raderkade lights with the Havenwijk: " + wijk("anker_raderkade_2"));
        helper.assertTrue(wijk("anker_stormvanger") == Z7Wijken.UITVINDER, "the Stormvanger lights with the Uitvinderswijk");
        helper.assertTrue(Z7Wijken.wijk(0, 0) == Z7Wijken.BUITEN, "outside zone 7 nothing changes");
        helper.assertTrue(QuestMotor.ACTIES.containsKey("z7_stad") && QuestMotor.ACTIES.containsKey("z7_licht"), "contract actions registered");
        for (String s : StadPlekken.PUZZEL_PLEK.values()) {
            helper.assertTrue(Z7WereldPlekken.plek(s) != null, "puzzle spot " + s);
        }
        for (String s : StadPlekken.HALTE_PLEK.values()) {
            helper.assertTrue(Z7WereldPlekken.plek(s) != null, "tram stop spot " + s);
        }
        for (String a : List.of("anker_ophaalbrug_deel", "anker_klokspits_parade", "anker_tram_perron", "zuidpoort_klok", "centrale_guhrad")) {
            helper.assertTrue(Z7WereldPlekken.plek(a) != null, "spot " + a);
        }
        Language t = Language.getInstance();
        String k = StadPuzzels.K;
        for (String w : Z7Wijken.WIJKEN) {
            for (String d : List.of("titel", "intro", "weer", "klaar")) {
                helper.assertTrue(t.has(k + w + "." + d), "text " + k + w + "." + d);
            }
            helper.assertTrue(t.has(Z7Stad.K + "licht." + w + ".titel") && t.has(Z7Stad.K + "wijk." + w), "ward texts " + w);
        }
        for (int s = 0; s < StadPuzzels.SPOELEN.length; s++) {
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(t.has(k + "uitvinder.spoel." + s + "." + i), "coil option " + s + "." + i);
            }
        }
        for (String h : StadPlekken.HALTE_PLEK.keySet()) {
            helper.assertTrue(t.has(Tram.K + "halte." + h) && t.has(Tram.K + "naar." + h), "stop texts " + h);
        }
        helper.assertTrue(t.has(Z7Stad.K + "brug.titel") && t.has(Z7Stad.K + "ontwaak.titel") && t.has("entity.guhs.vw_tramcabine"), "scene texts");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B)
    public static void actiesZettenDeStad(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        helper.assertTrue(StadData.aantalWijken(p) == 0 && !StadData.vol(p), "a new player sees a silent city");
        QuestMotor.ACTIES.get("z7_licht").accept(p, "haven");
        QuestMotor.ACTIES.get("z7_licht").accept(p, "platteland");
        helper.assertTrue(StadData.licht(p, Z7Wijken.HAVEN) == Z7Wijken.HALF && StadData.licht(p, Z7Wijken.PLATTELAND) == Z7Wijken.HALF
                && StadData.licht(p, Z7Wijken.AMBACHT) == 0, "two wards half");
        StadPayloads.Staat s = StadData.staat(p);
        helper.assertTrue(s.wijk(Z7Wijken.HAVEN) == 1 && s.wijk(Z7Wijken.PLATTELAND) == 1 && s.wijk(Z7Wijken.STATION) == 0 && !s.vlag(StadPayloads.VOL),
                "the client gets the wards: " + s);
        QuestMotor.ACTIES.get("z7_licht").accept(p, "vol");
        helper.assertTrue(StadData.vol(p) && StadData.staat(p).vlag(StadPayloads.VOL), "vol after step 4");
        for (String v : List.of("poortwachter", "tram", "klok")) {
            QuestMotor.ACTIES.get("z7_stad").accept(p, v);
            helper.assertTrue(StadData.vlag(p, v), "flag " + v);
        }
        s = StadData.staat(p);
        helper.assertTrue(s.vlag(StadPayloads.POORTWACHTER) && s.vlag(StadPayloads.TRAM) && s.vlag(StadPayloads.KLOK) && !s.vlag(StadPayloads.BRUG),
                "flags reach the client");
        QuestMotor.ACTIES.get("z7_stad").accept(p, "brug");
        helper.assertTrue(StadScenes.brugBezig(p) && !StadData.vlag(p, "brug"), "the bridge scene plays first");
        StadScenes.brugKlaar(p);
        helper.assertTrue(StadData.vlag(p, "brug") && !StadScenes.brugBezig(p), "then the bridge is down (and z7:brug_omlaag is sent)");
        QuestMotor.ACTIES.get("z7_licht").accept(p, "uit");
        helper.assertTrue(StadData.aantalWijken(p) == 0 && !StadData.vol(p), "dev reset");
        weg(helper, p);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B)
    public static void puzzelsOplosbaar(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        for (String w : Z7Wijken.WIJKEN) {
            StadPuzzels.open(p, w, null);
            helper.assertTrue(w.equals(StadPuzzels.open(p)), "puzzle " + w + " opens");
            helper.assertTrue(StadPuzzels.losOp(p), "puzzle " + w + " is solvable with its solution");
            helper.assertTrue(StadData.puzzelOpgelost(p, w) && StadPuzzels.open(p) == null, "puzzle " + w + " counted");
        }
        // a mistake: a valve too early snaps everything shut, the puzzle stays open
        StadPuzzels.open(p, "ambacht", null);
        StadPuzzels.kies(p, StadPuzzels.AMB_GOEDE_VORM);
        StadPuzzels.kies(p, 10);
        StadPuzzels.kies(p, 12);
        helper.assertTrue("ambacht".equals(StadPuzzels.open(p)), "a wrong valve does not solve it");
        for (int k : new int[]{10, 11, 12, 13}) {
            StadPuzzels.kies(p, k);
        }
        helper.assertTrue(StadPuzzels.open(p) == null, "after the mistake the rhyme still works");
        // the lock: a gate never opens on unequal water
        StadPuzzels.open(p, "haven", null);
        StadPuzzels.kies(p, 3);
        StadPuzzels.kies(p, 4);
        helper.assertTrue("haven".equals(StadPuzzels.open(p)), "Ronkie can't leave through a closed gate");
        StadPuzzels.vergeet(p);
        helper.assertTrue(StadPuzzels.adres(0, 0, 1) == 0 && StadPuzzels.adres(1, 0, 1) == 3, "switch network");
        weg(helper, p);
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = B)
    public static void tramRekent(GameTestHelper helper) {
        float l = (float) (Math.PI * 2 * Tram.R), v = Tram.RONDRIT;
        float duur = TramCabine.duur(l, v);
        helper.assertTrue(duur > 50 && duur < 70, "a round trip takes about a minute: " + duur);
        helper.assertTrue(TramCabine.afstand(l, v, 0) == 0 && Math.abs(TramCabine.afstand(l, v, duur) - l) < 0.01f, "start and end of the lap");
        float vorige = 0;
        for (float t = 0.25f; t <= duur; t += 0.25f) {
            float d = TramCabine.afstand(l, v, t);
            helper.assertTrue(d >= vorige - 1e-3f && d - vorige <= v * 0.25f + 0.05f, "smooth and never faster than the cable: t " + t);
            vorige = d;
        }
        helper.assertTrue(TramCabine.afstand(l, v, 0.5f) < v * 0.5f, "it starts slowly");
        for (String h : StadPlekken.HALTE_PLEK.keySet()) {
            helper.assertTrue(Tram.dichtste(Tram.hoek(h)).equals(h), "stop " + h + " is the nearest to its own angle");
            double y = Tram.opRing(Tram.hoek(h)).y;
            helper.assertTrue(y < Tram.KABEL_Y && y > Tram.KABEL_Y - 6, "the cabin hangs under the cable");
        }
        ServerLevel sl = helper.getLevel();
        helper.assertTrue(Z7Stad.CABINE.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.EVENT) != null, "the cabin entity exists");
        helper.assertTrue(Z7Stad.CABINE.get().canSerialize(), "riding needs a serializable type");
        helper.succeed();
    }
}
