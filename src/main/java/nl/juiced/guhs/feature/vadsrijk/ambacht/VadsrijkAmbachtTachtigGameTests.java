package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken.Groep;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PlekWereld.Spot;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.zone6.wezens.loot.Z6Loot;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Loot;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.11 "Ambachten tot 80": every continent spot has its own level (40-80, zones 1-5 stay on their tiers), xp and yield follow it, the cap
 * never cuts saved xp, the top materials and their recipes, something new every few levels, the Meesterproeven. Run:
 * {@code runGameTestServer -Pgt=VadsrijkAmbachtTachtig}.
 */
public class VadsrijkAmbachtTachtigGameTests {
    private static final String BATCH = "vadsrijk_ambacht_tachtig";

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        Questlog.wisAlles(p);
        AmbachtData.reset(p);
        p.getInventory().clearContent();
        return p;
    }

    private static Spot spot(GameTestHelper helper, Groep g, int n) {
        Spot s = new Spot(g.id() + "_x" + n, g, List.of(helper.absolutePos(new BlockPos(1 + n, 2, 3))), List.of());
        Grondstoffen.get(helper.getLevel().getServer()).wis(s.id());
        return s;
    }

    private static void herstel() {
        AmbachtXp.zones(ZonePoort.open());
    }

    private static int tel(ServerPlayer p, String id) {
        return MateriaalTas.tel(p, x -> Materialen.van(x) != null && Materialen.van(x).id().equals(id));
    }

    /** Every group of zones 6/7 and the no-man's-land has its own level (40-80), no other group has; hard and easy spots in zone 7. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void elkePlekZijnLevel(GameTestHelper helper) {
        TreeSet<Integer> z7 = new TreeSet<>();
        for (Groep g : AmbachtPlekken.GROEPEN) {
            if (PiepHaken.is(g)) {
                continue;   // (Het Piep Paradijs: own levels 48-75, VadsrijkAmbachtPiepGameTests)
            }
            boolean continent = g.zone() >= 6;
            helper.assertTrue(g.eigenLevel() == continent, g.id() + ": own level only on the continent");
            if (continent) {
                helper.assertTrue(g.level() >= 40 && g.level() <= 80 && Verzamelen.nodig(g) == g.level(), g.id() + ": level " + g.level());
                if (g.zone() == 7) {
                    z7.add(g.level());
                }
            } else {
                helper.assertTrue(g.level() == (g.soort() == NodeSoort.KORF ? Imkeren.korfLevel(g.tier()) : AmbachtXp.tierLevel(g.tier())),
                        g.id() + ": zones 1-5 on their tier");
            }
        }
        helper.assertTrue(z7.first() <= 47 && z7.last() == 80, "zone 7 from zone-5 levels up to 80: " + z7);
        helper.assertTrue(AmbachtPlekken.groep("z7_mijn_kopermijn").level() == 80 && AmbachtPlekken.groep("z7_mijn_proefveld").level() >= 70, "the hardest spots");
        // no gap of more than 4 levels between the spots, 40 up to the cap, for both gathering ambachten
        for (Ambacht a : List.of(Ambacht.VERZAMELEN, Ambacht.VISSEN)) {
            TreeSet<Integer> l = new TreeSet<>();
            Ontgrendel.plekken(a, 0, 80).forEach(g -> l.add(g.level()));
            l.add(80);
            geenGaten(helper, a, l, 4);
        }
        helper.succeed();
    }

    private static void geenGaten(GameTestHelper helper, Ambacht a, TreeSet<Integer> l, int max) {
        int vorige = 40;
        for (int x : l.tailSet(40)) {
            helper.assertTrue(x - vorige <= max, a.id + ": nothing new between " + vorige + " and " + x + " of " + l);
            vorige = x;
        }
        helper.assertTrue(vorige == 80, a.id + ": up to 80");
    }

    /** Smeden and Koken: something new at least every 3 levels from 40 to 80; nothing stronger than the T7 row. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void receptenTotTachtig(GameTestHelper helper) {
        for (Ambacht a : List.of(Ambacht.SMEDEN, Ambacht.KOKEN)) {
            TreeSet<Integer> l = new TreeSet<>();
            Ontgrendel.recepten(a, 0, 80).forEach(r -> l.add(r.level()));
            geenGaten(helper, a, l, 3);
        }
        for (String id : List.of("gloeibrons", "ketelhout", "vonkenbloem", "tandwielkarper")) {
            Materialen.Materiaal m = Materialen.ALLE.get(id);
            helper.assertTrue(m != null && m.top() && m.tier() == 7 && Materialen.top(m.soort()) == m && !Materialen.van(m.soort(), 7).contains(m), id + ": a top material");
            helper.assertTrue(Recepten.ALLE.values().stream().anyMatch(r -> r.level() >= 70 && r.in().stream().anyMatch(i -> i.opties().contains(id))), id + " has a recipe");
            helper.assertTrue(Recepten.ALLE.values().stream().noneMatch(r -> r.level() < 70 && r.in().stream().anyMatch(i -> i.opties().contains(id))),
                    id + ": not asked below level 70");
            helper.assertTrue(!Bestelbord.POOL.containsKey("breng_" + id), id + ": no order for it");
        }
        for (Recepten.Recept r : Recepten.ALLE.values()) {
            helper.assertTrue(!Recepten.toon(r).isEmpty(), r.id() + " gives something");
            // (user decisions: the Post only takes deco/clothing on the list home, the vw_ deco stays in Vadswatt)
            helper.assertTrue(!r.soort().equals("post") || nl.juiced.guhs.feature.vadsrijk.scheiding.ThuisWaren.mag(Recepten.toon(r)), r.id() + " may go home");
        }
        Brouwsels.DRANKEN.values().stream().filter(d -> d.tier() == 7).forEach(d -> helper.assertTrue(d.vads() <= 3400 && d.energie() <= 400, d.id() + ": never stronger than T7"));
        // the story steps ask less
        helper.assertTrue(Recepten.van("kompaskoord").level() == 40 && Recepten.van("raderkoppeling").level() == 48, "story crafts: 40 and 48");
        helper.succeed();
    }

    /** Xp and yield by the spot's level: the tier amounts at the tier starts, smoothly up in between and to 80. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void xpVolgtDePlek(GameTestHelper helper) {
        for (int t = 1; t <= 7; t++) {
            helper.assertTrue(AmbachtXp.plekXp(AmbachtXp.TIER_MIN[t]) == AmbachtXp.VERZAMEL[t], "tier " + t + " start: the tier amount");
        }
        for (int l = 2; l <= 80; l++) {
            int stap = AmbachtXp.plekXp(l) - AmbachtXp.plekXp(l - 1);
            helper.assertTrue(stap >= 0 && stap <= 6, "smooth at " + l + ": +" + stap);
        }
        helper.assertTrue(AmbachtXp.verzamelPlek(48, 62) == 105 && AmbachtXp.verzamelPlek(48, 63) == 52, "half xp far above the spot");
        helper.assertTrue(AmbachtXp.plekExtra(56) == 0 && AmbachtXp.plekExtra(68) == 1 && AmbachtXp.plekExtra(80) == 2, "extra yield of hard spots");
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper);
        try {
            AmbachtXp.zones(7);
            Groep g = AmbachtPlekken.groep("z7_mijn_kopermijn");
            AmbachtData.zetLevel(p, Ambacht.VERZAMELEN, 79);
            Spot s = spot(helper, g, 0);
            helper.assertTrue(Verzamelen.doeOogst(p, sl, s, 0).equals("vadsrijk.ambacht.oogst.te_laag"), "79 is too low for the deep Kopermijn");
            AmbachtData.zetLevel(p, Ambacht.VERZAMELEN, 80);
            Verzamelen.LAATSTE.remove(p.getUUID());
            Verzamelen.maakZeldzaam(p, s);
            helper.assertTrue(Verzamelen.doeOogst(p, sl, s, 2).isEmpty(), "80 gathers it");
            helper.assertTrue(tel(p, "vadskoper") >= 9 && tel(p, "gloeibrons") == 1, "glittering: 3x (1 + 2) copper and glow bronze: " + tel(p, "vadskoper"));
            // T7 wood is always wood; the resin comes next to it
            Groep h = AmbachtPlekken.groep("z7_hout_wortelhoeve");
            for (int i = 0; i < 12; i++) {
                Spot x = spot(helper, h, 1 + i % 4);
                Verzamelen.maakVol(p, x);
                Verzamelen.LAATSTE.remove(p.getUUID());
                int voor = tel(p, "stoomeikhout");
                helper.assertTrue(Verzamelen.doeOogst(p, sl, x, 0).isEmpty() && tel(p, "stoomeikhout") > voor, "wood every time");
            }
            helper.assertTrue(tel(p, "ketelhout") == 0, "no top material below level 70");
            // the rare crystals of T6/T7 are their own zone's
            helper.assertTrue(!Z7Loot.KRISTALLEN.equals(Z6Loot.KRISTALLEN), "own crystals");
            for (String k : List.of(Z6Loot.KRISTALLEN.get(0), Z7Loot.KRISTALLEN.get(0), Z7Loot.KRISTALLEN.get(1))) {
                ItemStack st = nl.juiced.guhs.feature.vadsrijk.zone2.systemen.Kristallen.stack(k, 0, 1);
                helper.assertTrue(!st.isEmpty(), k + " is a crystal");
            }
        } finally {
            herstel();
        }
        helper.succeed();
    }

    /** The cap: 60 closed, 80 open; a lower cap never cuts xp that is there (and never lets it grow). */
    @GuhTest(template = "empty", batch = BATCH)
    public static void capKniptGeenXp(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            AmbachtXp.zones(7);
            AmbachtData.zetLevel(p, Ambacht.KOKEN, 78);
            long xp = AmbachtData.xp(p, Ambacht.KOKEN);
            helper.assertTrue(AmbachtData.level(p, Ambacht.KOKEN) == 78 && AmbachtXp.CAP == 80, "78 of 80");
            AmbachtXp.zones(6);
            helper.assertTrue(AmbachtData.level(p, Ambacht.KOKEN) == 60, "shown as 60 while zone 7 is closed");
            AmbachtData.geefXp(p, Ambacht.KOKEN, 5000, false);
            helper.assertTrue(AmbachtData.xp(p, Ambacht.KOKEN) == xp, "nothing lost, nothing gained");
            AmbachtXp.zones(7);
            helper.assertTrue(AmbachtData.level(p, Ambacht.KOKEN) == 78, "78 again");
            // who stands exactly on today's cap of 60 stays 60 when the cap rises
            AmbachtXp.zones(6);
            AmbachtData.zetLevel(p, Ambacht.VISSEN, 60);
            AmbachtData.geefXp(p, Ambacht.VISSEN, 5000, false);
            AmbachtXp.zones(7);
            helper.assertTrue(AmbachtData.level(p, Ambacht.VISSEN) == 60 && AmbachtXp.inLevel(AmbachtData.xp(p, Ambacht.VISSEN)) == 0, "60 stays 60");
        } finally {
            herstel();
        }
        helper.succeed();
    }

    /** The Meesterproeven: only at 80 with zone 7 open; the hooks count; all done = the star and the title. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void meesterproeven(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            for (Ambacht a : Ambacht.values()) {
                int n = Meesterproeven.van(a).size();
                helper.assertTrue(n >= 3 && n <= 4 && Titels.van(Meesterproeven.titelId(a)) != null, a.id + ": 3-4 challenges + a title: " + n);
            }
            AmbachtXp.zones(7);
            AmbachtData.zetLevel(p, Ambacht.VERZAMELEN, 79);
            Groep top = AmbachtPlekken.groep("z7_mijn_kopermijn");
            Meesterproeven.oogst(p, top, top.level(), 2, true, null);
            helper.assertTrue(Meesterproeven.van(Ambacht.VERZAMELEN).stream().allMatch(x -> Meesterproeven.stand(p, x) == 0), "nothing counts at 79");
            AmbachtData.zetLevel(p, Ambacht.VERZAMELEN, 80);
            Meesterproeven.oogst(p, top, top.level(), 2, true, null);
            helper.assertTrue(Meesterproeven.stand(p, Meesterproeven.van(Ambacht.VERZAMELEN, "glinster")) == 1
                    && Meesterproeven.stand(p, Meesterproeven.van(Ambacht.VERZAMELEN, "perfect")) == 1, "a glittering perfect harvest counts");
            Meesterproeven.top(p, Ambacht.VERZAMELEN);
            Meesterproeven.korf(p, AmbachtPlekken.groep("z7_korf_molens"), Imkeren.MAX_RATEN);
            Meesterproeven.korf(p, AmbachtPlekken.groep("z7_korf_molens"), 2);
            helper.assertTrue(Meesterproeven.stand(p, Meesterproeven.van(Ambacht.VERZAMELEN, "top")) == 1
                    && Meesterproeven.stand(p, Meesterproeven.van(Ambacht.VERZAMELEN, "korf")) == 1, "top material + only a full hive");
            helper.assertTrue(!Meesterproeven.klaar(p, Ambacht.VERZAMELEN), "not done yet");
            for (Meesterproeven.Proef pr : Meesterproeven.van(Ambacht.VERZAMELEN)) {
                Meesterproeven.tel(p, Ambacht.VERZAMELEN, pr.id(), pr.doel());
            }
            helper.assertTrue(Meesterproeven.klaar(p, Ambacht.VERZAMELEN) && Titels.van(Meesterproeven.titelId(Ambacht.VERZAMELEN)).behaald().test(p)
                    && AmbachtData.heeft(p, "proeven_klaar", "verzamelen"), "the star + the title");
            // making: different things count once, a feast and a Meesterwerk only with 100 % Vadsigheid
            AmbachtData.zetLevel(p, Ambacht.KOKEN, 80);
            AmbachtData.zetLevel(p, Ambacht.SMEDEN, 80);
            Recepten.Recept feest = Recepten.van("raderfeestmaal"), mw = Recepten.van("meester_ring_t7"), klok = Recepten.van("post_racebril");
            Meesterproeven.gemaakt(p, feest, 99, 1);
            Meesterproeven.gemaakt(p, feest, 100, 2);
            helper.assertTrue(Meesterproeven.stand(p, Meesterproeven.van(Ambacht.KOKEN, "feest")) == 1 && Meesterproeven.stand(p, Meesterproeven.van(Ambacht.KOKEN, "menu")) == 1
                    && Meesterproeven.stand(p, Meesterproeven.van(Ambacht.KOKEN, "perfect")) == 1, "the perfect feast");
            Meesterproeven.gemaakt(p, mw, 90, 2);
            Meesterproeven.gemaakt(p, klok, 80, 2);
            helper.assertTrue(Meesterproeven.stand(p, Meesterproeven.van(Ambacht.SMEDEN, "perfect")) == 0 && Meesterproeven.stand(p, Meesterproeven.van(Ambacht.SMEDEN, "sieraden")) == 1
                    && Meesterproeven.stand(p, Meesterproeven.van(Ambacht.SMEDEN, "top")) == 1, "smithing challenges");
            Meesterproeven.gemaakt(p, mw, 100, 2);
            helper.assertTrue(Meesterproeven.stand(p, Meesterproeven.van(Ambacht.SMEDEN, "perfect")) == 1, "the perfect Meesterwerk");
            // the goals can be reached
            List<String> menu = new ArrayList<>();
            Recepten.ALLE.values().stream().filter(r -> r.ambacht() == Ambacht.KOKEN && r.tier() == 7 && (r.soort().equals("eten") || r.soort().equals("drank")))
                    .forEach(r -> menu.add(r.id()));
            helper.assertTrue(menu.size() >= Meesterproeven.van(Ambacht.KOKEN, "menu").doel(), "enough T7 dishes: " + menu.size());
        } finally {
            herstel();
            AmbachtData.reset(p);
        }
        helper.succeed();
    }

    /** The level-up line: what this level opens, only with zone 7 open and only of zones the player has been to. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void levelOpVertelt(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        try {
            AmbachtXp.zones(7);
            ZonePoort.zetHoogste(p, 7);
            helper.assertTrue(Ontgrendel.regel(p, Ambacht.SMEDEN, 71, 72) != null && Ontgrendel.regel(p, Ambacht.VERZAMELEN, 79, 80) != null, "something new at 72 and 80");
            ZonePoort.zetHoogste(p, 5);
            helper.assertTrue(Ontgrendel.regel(p, Ambacht.SMEDEN, 71, 72) == null && Ontgrendel.regel(p, Ambacht.VERZAMELEN, 79, 80) == null, "no spoilers of zone 7");
            AmbachtXp.zones(6);
            ZonePoort.zetHoogste(p, 7);
            helper.assertTrue(Ontgrendel.regel(p, Ambacht.SMEDEN, 11, 12) == null, "zone 7 closed: level-ups as today");
        } finally {
            ZonePoort.zetHoogste(p, 1);
            herstel();
        }
        helper.succeed();
    }

    /** User 2026-11-29: an action of zones 1-5 (craft level below 48) gives 20 % more; the continent does not; nothing else changes. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void boostZones1tot5(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        AmbachtData.reset(p);
        for (int lv : new int[] {1, 20, 46, 48, 55}) {
            AmbachtData.zetLevel(p, Ambacht.VISSEN, lv);
            long voor = AmbachtData.xp(p, Ambacht.VISSEN);
            long n = AmbachtData.geefXp(p, Ambacht.VISSEN, 100, false);
            helper.assertTrue(n == 100 && AmbachtData.xp(p, Ambacht.VISSEN) - voor == 100, "lv " + lv + ": orders and story stay " + n);
            AmbachtData.zetLevel(p, Ambacht.VISSEN, lv);
            long voor2 = AmbachtData.xp(p, Ambacht.VISSEN);
            long m = AmbachtData.geefXp(p, Ambacht.VISSEN, 100, true);
            long kreeg = AmbachtData.xp(p, Ambacht.VISSEN) - voor2;
            helper.assertTrue(m == kreeg && kreeg == (lv < 48 ? 120 : 100), "lv " + lv + " action: " + kreeg);
        }
        helper.assertTrue(AmbachtXp.boost(47) == 1.2 && AmbachtXp.boost(48) == 1.0, "the boost ends at the first continent tier");
        helper.succeed();
    }
}
