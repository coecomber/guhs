package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import nl.juiced.guhs.feature.vadsrijk.ambacht.AmbachtPlekken.Groep;
import nl.juiced.guhs.feature.vadsrijk.ambacht.PlekWereld.Spot;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.wereld.TegelBlokken;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcPayloads;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.Voltooiing;
import nl.juiced.guhs.feature.vadsrijk.vondst.VondstLook;
import nl.juiced.guhs.feature.vadsrijk.vondst.Vondsten;
import nl.juiced.guhs.feature.vadsrijk.zone5.wezens.Z5LuikMerken;
import nl.juiced.guhs.feature.vadsrijk.zone5.wezens.Z5WezensPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.11.6 "Vindbaar": the gathering spots in the book and the tracker ({@link PlekGids}) and the marks of Hoogvads' hatches and cloud
 * lifts ({@link Z5LuikMerken}). Run: {@code runGameTestServer -Pgt=VindbaarAmbacht}.
 */
public class VindbaarAmbachtGameTests {
    private static final String BATCH = "vindbaar_ambacht";

    private static ServerPlayer speler(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.setGameMode(GameType.SURVIVAL);
        Questlog.wisAlles(p);
        AmbachtData.reset(p);
        PiepHaken.zetGezien(p, false);
        ZonePoort.zetHoogste(p, 1);
        Spelers.data(p).extra.remove("grotten");
        Spelers.data(p).extra.remove("z5wezens_luik");
        Voltooiing.reset(p);
        return p;
    }

    /** The row of a spot group in the book's screen data (null: its category is not there). */
    private static CompoundTag boek(ServerPlayer p, Groep g) {
        ListTag zl = Voltooiing.schermData(p).getListOrEmpty("zones");
        for (int z = 0; z < zl.size(); z++) {
            CompoundTag zt = zl.getCompoundOrEmpty(z);
            if (!zt.getStringOr("id", "").equals(AmbachtBoek.BOEK.id())) {
                continue;
            }
            ListTag cl = zt.getListOrEmpty("c");
            for (int c = 0; c < cl.size(); c++) {
                if (cl.getCompoundOrEmpty(c).getStringOr("id", "").equals("plekken_" + g.zone())) {
                    int i = AmbachtPlekken.GROEPEN.stream().filter(x -> x.zone() == g.zone()).toList().indexOf(g);
                    return cl.getCompoundOrEmpty(c).getListOrEmpty("d").getCompoundOrEmpty(i);
                }
            }
        }
        return null;
    }

    /** A hidden area tells nothing; a discovered one its name, level, state and map point. Every zone. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void namenNaOntdekking(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Groep z1 = AmbachtPlekken.groep("z1_vis_vijver"), z3 = AmbachtPlekken.groep("z3_vis_moeras"), nl = AmbachtPlekken.groep("nl_vis_kar"),
                grot = AmbachtPlekken.groep("grot_zwamgrot_amb_1"), geheim = AmbachtPlekken.groep("z2_mijn_ijsgrot"), pp = AmbachtPlekken.groep("pp_pluk_theetuin");
        helper.assertTrue(PlekGids.dicht(p, z1).isEmpty() && PlekGids.dicht(p, z3).equals("zone") && PlekGids.dicht(p, nl).equals("zone")
                && PlekGids.dicht(p, grot).equals("grot") && PlekGids.dicht(p, geheim).equals("zone") && PlekGids.dicht(p, pp).equals("zone"), "a new player");
        CompoundTag r = boek(p, z3);
        helper.assertTrue(r != null && r.getBooleanOr("g", false) && !r.contains("n") && !r.getCompoundOrEmpty("plek").contains("pos")
                && !r.getCompoundOrEmpty("plek").contains("id"), "hidden row: " + r);
        // the Paradise: no category, no row, nothing with its name in the screens
        helper.assertTrue(boek(p, pp) == null, "no Paradise category before it is found");
        CompoundTag d = new CompoundTag();
        AmbachtSchermen.plekken(p, d);
        helper.assertTrue(!d.toString().contains("pp_"), "no Paradise in the Plekken tab");
        helper.assertTrue(!PlekGids.wijs(p, pp.id()) && !PlekGids.wijs(p, z3.id()) && PlekGids.volgRegel(p) == null, "a hidden spot cannot be pointed at");
        ZonePoort.zetHoogste(p, 7);
        PiepHaken.zetGezien(p, true);
        helper.assertTrue(PlekGids.dicht(p, geheim).equals("geheim") && PlekGids.dicht(p, grot).equals("grot"), "secrets and undiscovered caves stay hidden");
        for (Groep g : AmbachtPlekken.GROEPEN) {
            if (g.id().startsWith("t_")) {
                continue;   // (another test's own group)
            }
            helper.assertTrue(Language.getInstance().has(PlekGids.naamKey(g)), "a name for " + g.id());
            if (!PlekGids.dicht(p, g).isEmpty()) {
                continue;
            }
            CompoundTag t = PlekGids.rij(p, g);
            helper.assertTrue(t.getStringOr("n", "").equals(PlekGids.naamKey(g)) && t.getIntOr("lv", 0) == g.level() && t.getIntOr("st", -1) == PlekGids.NIET
                    && (g.anker() == null || t.contains("pos")), g.id() + ": " + t);
        }
        r = boek(p, pp);
        helper.assertTrue(r != null && !r.getBooleanOr("g", true) && r.getStringOr("n", "").equals(PlekGids.naamKey(pp)) && !r.contains("h"), "the theetuin by name: " + r);
        // too low: the level you need and yours
        AmbachtData.zetLevel(p, Ambacht.VISSEN, 20);
        CompoundTag laag = PlekGids.rij(p, AmbachtPlekken.groep("pp_vis_sluierval"));
        helper.assertTrue(laag.getIntOr("lv", 0) == 74 && laag.getIntOr("jij", 0) == 20, "74 needed, 20: " + laag);
        helper.succeed();
    }

    /** Standing in the radius is remembered (not the same as found); only for an area you know; the secret spots by being there. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void bezoekOnthouden(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        Groep g = AmbachtPlekken.groep("z1_pluk_weide_2"), z3 = AmbachtPlekken.groep("z3_pluk_kever"), geheim = AmbachtPlekken.groep("z1_vis_druipmeer"),
                pp = AmbachtPlekken.groep("pp_pluk_theetuin");
        BlockPos a = g.anker();
        p.snapTo(a.getX() + g.straal() + 4, a.getY(), a.getZ());
        PlekGids.bezoek(p);
        helper.assertTrue(PlekGids.staat(p, g) == PlekGids.NIET, "just outside its radius");
        p.snapTo(a.getX() + 5, a.getY() + 2, a.getZ());
        PlekGids.bezoek(p);
        helper.assertTrue(PlekGids.staat(p, g) == PlekGids.GEWEEST && boek(p, g).getByteOr("s", (byte) 0) == 1, "been there = busy in the book");
        helper.assertTrue(!AmbachtData.heeft(p, "plekken", g.id()), "a visit is not a harvest");
        p.snapTo(pp.anker().getX(), pp.anker().getY(), pp.anker().getZ());
        PlekGids.bezoek(p);
        helper.assertTrue(PlekGids.staat(p, pp) == PlekGids.NIET, "nothing of the Paradise before it is found");
        PiepHaken.zetGezien(p, true);
        PlekGids.bezoek(p);
        helper.assertTrue(PlekGids.staat(p, pp) == PlekGids.GEWEEST, "then the visit counts");
        p.snapTo(z3.anker().getX(), z3.anker().getY(), z3.anker().getZ());
        PlekGids.bezoek(p);
        helper.assertTrue(PlekGids.staat(p, z3) == PlekGids.NIET, "an unknown zone: not yet");
        p.snapTo(geheim.anker().getX(), geheim.anker().getY() + 30, geheim.anker().getZ());
        PlekGids.bezoek(p);
        helper.assertTrue(PlekGids.dicht(p, geheim).equals("geheim"), "not from above");
        p.snapTo(geheim.anker().getX() + 3, geheim.anker().getY() + 1, geheim.anker().getZ());
        PlekGids.bezoek(p);
        helper.assertTrue(PlekGids.dicht(p, geheim).isEmpty() && PlekGids.staat(p, geheim) == PlekGids.GEWEEST, "the secret lake by standing at it");
        Groep nl = AmbachtPlekken.groep("nl_vis_brug");
        p.snapTo(nl.anker().getX(), nl.anker().getY(), nl.anker().getZ());
        PlekGids.bezoek(p);
        helper.assertTrue(PlekGids.dicht(p, nl).isEmpty() && PlekGids.staat(p, nl) == PlekGids.GEWEEST, "the no-man's-land by walking there");
        helper.succeed();
    }

    /** A click points at it, the same again = off; the arrow goes to the nearest FULL real spot, and is gone after the harvest. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void aanwijzenEnOogsten(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        Groep g = AmbachtPlekken.groep("z1_vis_waterval");
        BlockPos a = g.anker();
        PlekWereld w = PlekWereld.get(sl.getServer());
        CompoundTag bewaard = w.saveVoorTest();
        Grondstoffen gs = Grondstoffen.get(sl.getServer());
        try {
            w.zetVoorTest(new PlekWereld());
            helper.assertTrue(PlekGids.wijs(p, g.id()) && PlekGids.wijst(p).equals(g.id()), "pointed at");
            NpcPayloads.VolgRegel v = PlekGids.volgRegel(p);
            helper.assertTrue(v != null && v.doel().isPresent() && PlekGids.punt(p, g).pos().equals(a), "not scanned yet: its anchor");
            // scanned: three spots; the nearest is empty, then the nearest full one
            BlockPos dicht = a.offset(2, 0, 0), vol = a.offset(6, 0, 0), ver = a.offset(20, 0, 0);
            CompoundTag t = new CompoundTag(), c = new CompoundTag();
            t.putInt(PlekWereld.VERSIE_SLEUTEL, PlekWereld.VERSIE);
            c.putLong("anker", a.asLong());
            ListTag spots = new ListTag();
            for (BlockPos b : List.of(dicht, vol, ver)) {
                CompoundTag s = new CompoundTag();
                ListTag pos = new ListTag();
                pos.add(LongTag.valueOf(b.asLong()));
                s.put("pos", pos);
                s.put("bloem", new ListTag());
                spots.add(s);
            }
            c.put("spots", spots);
            t.put(g.id(), c);
            w.zetVoorTest(PlekWereld.load(t));
            List<Spot> l = w.bekend(g);
            helper.assertTrue(l != null && l.size() == 3, "three known spots");
            l.forEach(s -> gs.wis(s.id()));
            gs.zetKlaar(l.get(0), sl.getGameTime() + 2000);
            p.snapTo(a.getX(), a.getY(), a.getZ());
            helper.assertTrue(PlekGids.punt(p, g).pos().equals(vol) && PlekGids.punt(p, g).vol(), "the nearest full spot: " + PlekGids.punt(p, g));
            for (Spot s : l) {
                gs.zetKlaar(s, sl.getGameTime() + 2000);
            }
            helper.assertTrue(PlekGids.punt(p, g).pos().equals(dicht) && !PlekGids.punt(p, g).vol() && PlekGids.volgRegel(p).extra().isPresent(), "all empty: the nearest, and it says so");
            // too low: the line says so and the harvest keeps its message; the arrow stays
            AmbachtData.zetLevel(p, Ambacht.VISSEN, 1);
            Groep hoog = AmbachtPlekken.groep("z1_vis_haven");
            helper.assertTrue(Verzamelen.nodig(hoog) == 1, "zone 1 asks no level");
            // the harvest
            gs.maakVol(l.get(1), false);
            Verzamelen.LAATSTE.remove(p.getUUID());
            helper.assertTrue(Verzamelen.doeOogst(p, sl, l.get(1), 0).isEmpty(), "harvested");
            helper.assertTrue(PlekGids.wijst(p).isEmpty() && PlekGids.volgRegel(p) == null && PlekGids.staat(p, g) == PlekGids.KLAAR, "found, and the arrow is gone");
            // off by hand
            PlekGids.wijs(p, g.id());
            PlekGids.wijs(p, g.id());
            helper.assertTrue(PlekGids.wijst(p).isEmpty(), "the same row again = off");
            l.forEach(s -> gs.wis(s.id()));
            // a too low level: red line, the same message, the arrow stays
            PiepHaken.zetGezien(p, true);
            Groep sluier = AmbachtPlekken.groep("pp_vis_sluierval");
            AmbachtData.zetLevel(p, Ambacht.VISSEN, 30);
            PlekGids.wijs(p, sluier.id());
            helper.assertTrue(PlekGids.volgRegel(p).extra().isPresent() && PlekGids.volgRegel(p).quest().startsWith("pp_"), "the level it needs");
            Spot s = new Spot("pp_vis_sluierval_t", sluier, List.of(helper.absolutePos(new BlockPos(2, 2, 2))), List.of());
            gs.wis(s.id());
            helper.assertTrue(Verzamelen.doeOogst(p, sl, s, 0).equals("vadsrijk.ambacht.oogst.te_laag") && PlekGids.wijst(p).equals(sluier.id()), "too low: as before");
            gs.wis(s.id());
        } finally {
            w.zetVoorTest(PlekWereld.load(bewaard));
        }
        helper.succeed();
    }

    /** The ways out of Hoogvads' hidden places and the cloud lifts are always marked, the two secret ways in only once you know them. */
    @GuhTest(template = "empty", batch = BATCH)
    public static void luikenZichtbaar(GameTestHelper helper) {
        ServerPlayer p = speler(helper);
        ServerLevel sl = helper.getLevel();
        for (Z5WezensPlekken.Luik l : Z5WezensPlekken.LUIKEN) {
            String doel = Z5LuikMerken.doel(l.id());
            helper.assertTrue(VondstLook.van(doel) != null && Language.getInstance().has(VondstLook.tipKey(doel)), l.id() + ": a look and a tip");
            boolean geheim = Z5LuikMerken.GEHEIM.containsKey(l.id());
            p.snapTo(l.klik().getX() + 10, l.klik().getY(), l.klik().getZ());
            helper.assertTrue(merk(p, sl, doel) == !geheim, l.id() + ": within 24 blocks " + (geheim ? "hidden" : "marked"));
            p.snapTo(l.klik().getX() + Vondsten.ALTIJD_ZICHT + 4, l.klik().getY(), l.klik().getZ());
            helper.assertTrue(!merk(p, sl, doel), l.id() + ": not from far away");
        }
        Z5WezensPlekken.Luik nest = luik("nest_in"), buik = luik("buik_in");
        p.snapTo(nest.klik().getX() + 2, nest.klik().getY(), nest.klik().getZ());
        helper.assertTrue(!Vondsten.pak(p, Z5LuikMerken.doel("nest_in"), "nest_in"), "a secret you don't know cannot be clicked through its mark");
        Voltooiing.markeerGebied(p, "z5_schuilnest");
        helper.assertTrue(merk(p, sl, Z5LuikMerken.doel("nest_in")), "marked once you have been inside");
        // a click on the mark works (too far: not)
        Z5WezensPlekken.Luik lift = luik("zuidvin_op");
        String doel = Z5LuikMerken.doel("zuidvin_op");
        p.snapTo(lift.klik().getX() + 15, lift.klik().getY(), lift.klik().getZ());
        helper.assertTrue(!Vondsten.pak(p, doel, "zuidvin_op"), "too far to click");
        p.snapTo(lift.klik().getX() + 2, lift.klik().getY(), lift.klik().getZ());
        helper.assertTrue(Vondsten.pak(p, doel, "zuidvin_op"), "the lift goes");
        helper.assertTrue(p.blockPosition().closerThan(lift.naar(), 6), "up in the city: " + p.blockPosition());
        nl.juiced.guhs.feature.vadsrijk.zone5.wezens.Z5Bouw.ga(p, sl, buik);
        helper.assertTrue(Z5LuikMerken.kent(p, "buik_in"), "a used hatch is known");
        helper.succeed();
    }

    private static boolean merk(ServerPlayer p, ServerLevel sl, String doel) {
        ListTag l = Vondsten.lijst(p, sl);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag t = l.getCompoundOrEmpty(i);
            if (t.getStringOr("doel", "").equals(doel)) {
                return t.getBooleanOr("klik", false) && t.getBooleanOr("altijd", false);
            }
        }
        return false;
    }

    private static Z5WezensPlekken.Luik luik(String id) {
        return Z5WezensPlekken.LUIKEN.stream().filter(l -> l.id().equals(id)).findFirst().orElseThrow();
    }

    /** On the real map tiles: no mark is inside a wall (the fins' lifts stood in the whale's belly wall). */
    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 600)
    public static void luikenOpDeKaart(GameTestHelper helper) {
        TegelBlokken t = new TegelBlokken(helper.getLevel());
        List<String> fout = new ArrayList<>();
        for (Z5WezensPlekken.Luik l : Z5WezensPlekken.LUIKEN) {
            VondstLook look = VondstLook.van(Z5LuikMerken.doel(l.id()));
            double mx = l.klik().getX() + 0.5 + look.dx(), my = l.klik().getY() + look.hoog(), mz = l.klik().getZ() + 0.5 + look.dz();
            // (the diamond floats 1.4 above its spot, the box you look at starts there)
            boolean vrij = t.staat(BlockPos.containing(mx, my + 1.4, mz)).getCollisionShape(helper.getLevel(), BlockPos.ZERO).isEmpty()
                    && !t.staat(BlockPos.containing(mx, my + 0.4, mz)).isCollisionShapeFullBlock(helper.getLevel(), BlockPos.ZERO);
            StringBuilder sb = new StringBuilder("LUIK " + l.id());
            for (Map.Entry<String, BlockPos> e : Map.of("klik", l.klik(), "naar", l.naar()).entrySet()) {
                sb.append(' ').append(e.getKey()).append(' ').append(e.getValue().toShortString());
                for (int y = -2; y <= 2; y++) {
                    sb.append(" | ").append(y).append(':');
                    for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        sb.append(' ').append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(t.staat(e.getValue().offset(d[0], y, d[1])).getBlock())
                                .getPath());
                    }
                }
            }
            com.mojang.logging.LogUtils.getLogger().info(sb.toString());
            if (!vrij) {
                fout.add(l.id() + " " + l.klik().toShortString());
            }
        }
        helper.assertTrue(fout.isEmpty(), "buried marks: " + fout);
        helper.succeed();
    }
}
