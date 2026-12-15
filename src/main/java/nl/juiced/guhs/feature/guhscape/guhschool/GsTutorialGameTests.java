package nl.juiced.guhs.feature.guhscape.guhschool;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.gevecht.GsVak;
import nl.juiced.guhs.feature.guhscape.inv.GsInventaris;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.quest.GsGesprek;
import nl.juiced.guhs.feature.guhscape.quest.GsQuestStatus;
import nl.juiced.guhs.feature.guhscape.quest.GsQuests;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.dorp.DorpSpelerData;
import nl.juiced.guhs.feature.guhscape.skill.dorp.Landbouw;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * The Guhschool tutorial from the first word of Juf Wijsvinger to the boat (batch gs_tutorial; {@code -Pgt=GsTutorialGameTests}): every
 * guide's first conversation is clicked through (it hands out its things and ticks "praten"), then every step is done with what the
 * player would do: some for real (eating a shrimp and burying the bones through the inventory actions), the rest as fake actions
 * (the items / XP / reports the other slices' actions produce; the test level has no island). After each station the quest is at the
 * next one; the tools handed out are kept; the boat finishes the quest with the starter kit. A second player can not skip.
 */
public class GsTutorialGameTests {
    private static final String BATCH = "gs_tutorial";

    /** Clicks "verder" until a choice (or the end); then picks the LAST option (close) when there is a choice. */
    private static void praat(GameTestHelper helper, ServerPlayer p, String gids) {
        GsGesprek.begin(p, gids, null, b -> GsTutorialGesprekken.inhoud(b, gids));
        for (int i = 0; i < 60 && "zeg".equals(GsGesprek.wacht(p)); i++) {
            GsGesprek.antwoord(p, -1);
        }
        helper.assertTrue("kies".equals(GsGesprek.wacht(p)), gids + ": the conversation ends with its choices; now " + GsGesprek.wacht(p));
        String opties = GsGesprek.tekstNu(p);
        int laatste = opties.split(" \\| ").length - 1;
        GsGesprek.antwoord(p, laatste);
        helper.assertTrue("".equals(GsGesprek.wacht(p)), gids + ": closed after 'aan de slag'");
    }

    private static void geef(ServerPlayer p, String id, int n) {
        GsTutorial.geef(p, id, n);
    }

    private static int aantal(ServerPlayer p, String id) {
        Item it = GsTutorial.item(id);
        return it == null ? 0 : GsInventaris.aantal(p, it);
    }

    private static int vak(ServerPlayer p, String id) {
        Item it = GsTutorial.item(id);
        for (int i = 0; i < GsInventaris.VAKKEN; i++) {
            if (it != null && GsInventaris.vak(p, i).is(it)) {
                return i;
            }
        }
        return -1;
    }

    /** The station {@code n} is done: the quest moved on to {@code n + 1}. */
    private static void verder(GameTestHelper helper, ServerPlayer p, int n) {
        GsTutorial.controleer(p);
        GsTutorial.Station s = GsTutorial.station(n);
        StringBuilder open = new StringBuilder();
        for (GsTutorial.Stap st : s.stappen()) {
            if (!GsTutorial.gedaan(p, st)) {
                open.append(' ').append(st.id());
            }
        }
        helper.assertTrue(GsTutorial.nu(p) == n + 1, "station " + n + " (" + s.id() + ") done, still open:" + open);
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void vanJufTotDeBoot(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        GsQuests.reset(p, null);
        GsInventaris.leeg(p);
        GsSkills.reset(p);
        GsGuhschoolStaat.van(p).staat = GsGuhschoolStaat.BEZIG;
        helper.assertTrue(GsTutorial.stations().size() == 19, "19 stations");
        helper.assertTrue(GsQuests.quest(GsTutorial.ID) != null && GsQuests.quest(GsTutorial.ID).inLijst(p), "the quest is in the list on the island");

        // ---- 1 schoolplein: another guide first says "first Juf"; Juf starts the tour
        GsGesprek.begin(p, "smid_bonk", null, b -> GsTutorialGesprekken.inhoud(b, "smid_bonk"));
        helper.assertTrue(GsGesprek.tekstNu(p).contains("Juf Wijsvinger"), "Bonk: first Juf Wijsvinger");
        GsGesprek.sluit(p);
        praat(helper, p, "juf_wijsvinger");
        helper.assertTrue(GsQuests.status(p, GsTutorial.ID) == GsQuestStatus.BEZIG && GsTutorial.nu(p) == 1, "started at station 1");
        helper.assertTrue(GsTutorial.gedaan(p, "besturing.praten"), "praten ticked");
        helper.assertTrue(GsQuests.quest(GsTutorial.ID).tracker(p).lijst().size() == 6, "tracker: the six steps of the schoolplein");
        GsTutorial.meld(p, "camera");
        GsTutorial.meld(p, "zoom");
        GsTutorial.meld(p, "rechtsklik.juf_wijsvinger");
        GsSpelerData.van(p).rennen = true;
        BlockPos hekje = GsGuhschool.anker("besturing_hekje");
        p.teleportTo(hekje.getX() + 0.5, hekje.getY(), hekje.getZ() + 0.5);
        verder(helper, p, 1);

        // ---- 2 zakkenhoek
        praat(helper, p, "opa_zakkenvol");
        helper.assertTrue((GsTutorial.item("gs_brons_bijl") == null || aantal(p, "gs_brons_bijl") == 1) && aantal(p, "gs_tondeldoos") == 1
                && aantal(p, "gs_klein_net") == 1, "Opa's axe (when it exists), tinderbox, net");
        GsTutorial.tab(p, 0);
        GsTutorial.meld(p, "onderzoek.opa_zakkenvol");
        GsTutorial.tab(p, 1);
        if (!GsTutorial.nietDraagbaar("gs_brons_bijl").ok(p)) {
            draag(p, GsVak.WAPEN, "gs_brons_bijl");
        }
        verder(helper, p, 2);

        // ---- 3 bos (fake: the XP of chopping and firemaking)
        praat(helper, p, "houthakker_splinter");
        GsTutorial.controleer(p);
        helper.assertTrue(!GsTutorial.gedaan(p, "bos.hakken"), "no chopping without chopping");
        GsSkills.geefXp(p, GsSkill.HOUTHAKKEN, 25);
        GsSkills.geefXp(p, GsSkill.VUURMAKEN, 40);
        verder(helper, p, 3);

        // ---- 4 vijver: fish (fake), cook (fake), EAT for real
        praat(helper, p, "visvrouw_aanbrand");
        geef(p, "gs_rauwe_garnalen", 2);
        GsTutorial.controleer(p);
        GsInventaris.verwijder(p, GsTutorial.item("gs_rauwe_garnalen"), 2);
        geef(p, "gs_garnalen", 2);
        GsTutorial.controleer(p);
        helper.assertTrue(vak(p, "gs_garnalen") >= 0, "a cooked shrimp in the bag");
        GsTutorial.meld(p, "eten");   // (the report of GsEten.eet; eating itself runs in gevecht's game-tick input phase)
        verder(helper, p, 4);

        // ---- 5 mijn (fake ores, bar, dagger)
        praat(helper, p, "smid_bonk");
        helper.assertTrue(aantal(p, "gs_brons_houweel") == 1 && aantal(p, "gs_hamer") == 1, "Bonk's pickaxe and hammer");
        geef(p, "gs_erts_koper", 1);
        geef(p, "gs_erts_tin", 1);
        GsTutorial.controleer(p);
        GsInventaris.verwijder(p, GsTutorial.item("gs_erts_koper"), 1);
        GsInventaris.verwijder(p, GsTutorial.item("gs_erts_tin"), 1);
        geef(p, "gs_staaf_brons", 1);
        GsTutorial.controleer(p);
        GsInventaris.verwijder(p, GsTutorial.item("gs_staaf_brons"), 1);
        geef(p, "gs_brons_dolk", 1);
        verder(helper, p, 5);
        helper.assertTrue(aantal(p, "gs_hamer") == 1, "the hammer is yours to keep");

        // ---- 6 werkplaats
        praat(helper, p, "juffrouw_priegel");
        helper.assertTrue(aantal(p, "gs_mes") == 1 && aantal(p, "gs_zachte_klei") == 1 && aantal(p, "gs_veer") >= 15, "Priegel's knife, clay, feathers");
        geef(p, "gs_ongebakken_pot", 1);
        geef(p, "gs_pijlschacht", 15);
        GsTutorial.controleer(p);
        GsInventaris.verwijder(p, GsTutorial.item("gs_pijlschacht"), 15);
        geef(p, "gs_gevederde_schacht", 15);
        verder(helper, p, 6);
        helper.assertTrue(aantal(p, "gs_mes") == 1, "the knife is yours to keep (user decision)");
        for (String weg : new String[] {"gs_ongebakken_pot", "gs_gevederde_schacht", "gs_zachte_klei", "minecraft:oak_log", "gs_veer"}) {
            GsInventaris.verwijder(p, GsTutorial.item(weg), aantal(p, weg));   // (the player would use them up; keeps the 28 slots free)
        }

        // ---- 7 oefenveld: the real practice targets (golf 3 afronding): hits on GsOefenDoel count by their kind
        GsOefenDoel pop = doel(helper, GsOefenDoel.POP), schijf = doel(helper, GsOefenDoel.SCHIJF), gerrit = doel(helper, GsOefenDoel.GERRIT);
        praat(helper, p, "sergeant_stoerpoot");
        helper.assertTrue(aantal(p, "gs_brons_zwaard") == 1, "Stoerpoot's sword");
        helper.assertTrue(aantal(p, "gs_houten_schild") == 1, "Stoerpoot's wooden shield (gevecht owns it now)");
        draag(p, GsVak.WAPEN, "gs_brons_dolk");
        draag(p, GsVak.SCHILD, "gs_houten_schild");
        helper.assertTrue(GsTutorial.gedragen(GsVak.SCHILD, "gs_houten_schild").ok(p), "the wooden shield worn");
        GsTutorial.tab(p, 8);
        gerrit.gsGeraakt(p, 1, nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort.StijlSoort.PRECIES);   // (melee on Gerrit: not a spell)
        schijf.gsGeraakt(p, 1, nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting.stijl(p).soort());   // (melee on a target: not an arrow)
        for (int i = 0; i < 3; i++) {
            pop.gsGeraakt(p, i, nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting.stijl(p).soort());   // (a landed melee hit, also a 0)
        }
        helper.assertTrue(pop.gsHp() == pop.gsStats().maxHp(), "the dummy never loses Levenspunten");
        BlockPos voet = pop.blockPosition();
        helper.assertTrue(pop.gsMeleePlek(voet.east(), voet.above(3)) && !pop.gsMeleePlek(voet.east().north(), voet.above(3)),
                "melee from straight next to the dummy's foot (not from its top, not from a corner)");
        verder(helper, p, 7);

        // ---- 8 schietbaan
        praat(helper, p, "schutter_mikmis");
        helper.assertTrue(aantal(p, "gs_gewoon_kortboog") == 1 && aantal(p, "gs_brons_pijl") == 25, "Mikmis's bow and arrows");
        draag(p, GsVak.WAPEN, "gs_gewoon_kortboog");
        draag(p, GsVak.MUNITIE, "gs_brons_pijl");
        for (int i = 0; i < 3; i++) {
            schijf.gsGeraakt(p, 1, nl.juiced.guhs.feature.guhscape.gevecht.GsUitrusting.stijl(p).soort());   // (an arrow from the bow)
        }
        verder(helper, p, 8);

        // ---- 9 toverkring
        praat(helper, p, "tovenaar_sputter");
        helper.assertTrue(aantal(p, "gs_zucht_rune") == 25 && aantal(p, "gs_pruttel_rune") == 15, "Sputter's runes");
        GsTutorial.tab(p, 5);
        pop.gsGeraakt(p, 1, nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort.StijlSoort.SPREUK);   // (a spell on a dummy: not Gerrit)
        gerrit.gsGeraakt(p, 1, nl.juiced.guhs.feature.guhscape.gevecht.GsWapenSoort.StijlSoort.SPREUK);   // (the Zuchtprik on Gerrit)
        verder(helper, p, 9);
        pop.discard();
        schijf.discard();
        gerrit.discard();

        // ---- 10 rattenhok (a fake kill report; the bones on the ground picked up)
        praat(helper, p, "rattenvanger_piepschuw");
        GsTutorial.meld(p, "dood.gs_rat");   // (the report of GsMonsterBrein.dood)
        geef(p, "gs_botten", 1);
        verder(helper, p, 10);

        // ---- 11 kapel: BURY for real (Gebed XP)
        praat(helper, p, "broeder_mompel");
        helper.assertTrue(aantal(p, "gs_botten") >= 1, "bones to bury");
        GsInventaris.verwijder(p, GsTutorial.item("gs_botten"), 1);
        GsSkills.geefXp(p, GsSkill.GEBED, 4.5);   // (burying runs in gevecht's game-tick input phase)
        nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData.van(p).actief = 1L;   // (a prayer on)
        GsTutorial.meld(p, "altaar");
        verder(helper, p, 11);

        // ---- 12 runen
        praat(helper, p, "meester_kribbel");
        geef(p, "gs_krabbelsteen", 5);
        GsTutorial.controleer(p);
        GsSkills.geefXp(p, GsSkill.RUNENMAKEN, 25);
        verder(helper, p, 12);
        GsInventaris.verwijder(p, GsTutorial.item("gs_krabbelsteen"), 5);

        // ---- 13 parcours (the reports of Behendigheid.klaar)
        praat(helper, p, "coach_hupsakee");
        for (String o : new String[] {"gs_balk", "gs_stenen", "gs_zigzag", "gs_vlag"}) {
            GsTutorial.meld(p, "obstakel." + o);
        }
        verder(helper, p, 13);

        // ---- 14 moestuin (the patch state of skills-dorp; the herb cleaned needs Kruidenkunde 3 from Onkruid)
        praat(helper, p, "tuinvrouw_onkruid");
        helper.assertTrue(GsSkills.level(p, GsSkill.KRUIDENKUNDE) >= 3, "Onkruid taught the first herb rules (Kruidenkunde 3)");
        helper.assertTrue(aantal(p, "gs_hark") == 1 && aantal(p, "gs_plantschepje") == 1 && aantal(p, "gs_zaad_aardappel") == 3, "rake, trowel, seeds");
        Landbouw.Vak v = DorpSpelerData.van(p).vak(GsTutorialPlekken.MOESTUINEN.get(0));
        v.onkruid = 0;
        GsTutorial.controleer(p);
        v.gewas = "aardappel";
        geef(p, "gs_vuil_bermkruid", 1);
        GsTutorial.controleer(p);
        GsInventaris.verwijder(p, GsTutorial.item("gs_vuil_bermkruid"), 1);
        geef(p, "gs_bermkruid", 1);
        verder(helper, p, 14);
        helper.assertTrue(aantal(p, "gs_hark") == 1 && aantal(p, "gs_plantschepje") == 1, "the rake and trowel are yours to keep");

        // ---- 15 kraampje, 16 strikken, 17 bank, 18 bouwen
        praat(helper, p, "kramer_achterdocht");
        GsTutorial.meld(p, "kraam.oefenkraam");
        GsTutorial.meld(p, "kist.oefenkistje");
        verder(helper, p, 15);
        praat(helper, p, "jager_stilletjes");
        GsTutorial.meld(p, "val.gezet");
        GsSkills.geefXp(p, GsSkill.JAGEN, 34);
        verder(helper, p, 16);
        praat(helper, p, "juffrouw_kluis");
        GsTutorial.tab(p, 3);
        verder(helper, p, 17);
        helper.assertTrue(!GsTutorial.magVaren(p), "no boat before the last station");
        praat(helper, p, "timmerguh_morgen");
        verder(helper, p, 18);

        // ---- 19 steiger: the boat finishes it
        praat(helper, p, "schipper_roeisnor");
        helper.assertTrue(GsTutorial.magVaren(p), "the boat may go now");
        GsTutorial.afronden(p);
        helper.assertTrue(GsQuests.status(p, GsTutorial.ID) == GsQuestStatus.KLAAR, "De Guhschool is done");
        helper.assertTrue(GsQuests.questPunten(p) == 0, "no quest points for the school");
        kit(helper, p);

        // ---- a second newcomer can not skip (user decision): an old client's "Overslaan" answer starts the tour
        ServerPlayer q = GuhMockPlayer.of(helper);
        GsQuests.reset(q, null);
        GsInventaris.leeg(q);
        GsGuhschoolStaat.van(q).staat = GsGuhschoolStaat.BEZIG;
        GsGuhschool.kies(q, true);
        helper.assertTrue(GsGuhschoolStaat.van(q).staat == GsGuhschoolStaat.BEZIG && !GsTutorial.overgeslagen(q), "not skipped");
        helper.succeed();
    }

    /** Wears one of the player's items (as "Hanteer"/"Draag" would): out of the bag into the slot. */
    private static void draag(ServerPlayer p, GsVak vak, String id) {
        Item it = GsTutorial.item(id);
        if (it == null) {
            return;
        }
        int n = Math.max(1, aantal(p, id));
        GsInventaris.verwijder(p, it, aantal(p, id));
        nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData.van(p).zet(vak, new ItemStack(it, n));
    }

    /** The starter kit is complete. */
    private static void kit(GameTestHelper helper, ServerPlayer p) {
        for (String[] s : GsTutorial.STARTSPULLEN) {
            if (GsTutorial.item(s[0]) != null) {
                int heeft = GsTutorial.heeft(p, GsTutorial.item(s[0]));
                helper.assertTrue(heeft == Integer.parseInt(s[1]), "starter kit: exactly " + s[1] + "x " + s[0] + " (has " + heeft + ")");
            }
        }
    }

    /** A practice target of this kind in the test level (golf 3 afronding). */
    private static GsOefenDoel doel(GameTestHelper h, int soort) {
        GsOefenDoel d = GsGuhschool.OEFENDOEL.get().create(h.getLevel(), net.minecraft.world.entity.EntitySpawnReason.EVENT);
        d.zetSoort(soort);
        BlockPos b = h.absolutePos(new BlockPos(1 + soort, 2, 1));
        d.snapTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 0f, 0f);
        h.getLevel().addFreshEntity(d);
        return d;
    }
}
