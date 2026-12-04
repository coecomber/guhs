package nl.juiced.guhs.feature.vadsrijk.zone10.wezens;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.AltijdBonus;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdier;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.npc.Questlog;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Ids;
import nl.juiced.guhs.feature.vadsrijk.zone10.Z10Stand;
import nl.juiced.guhs.feature.vadsrijk.zone10.wereld.Z10WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.figuren.Z10Figuren;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.loot.Z10Loot;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.loot.Z10Sets;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.BergWezens;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.Persknechten;
import nl.juiced.guhs.feature.vadsrijk.zone10.wezens.mob.Z10Wezen;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone-10 creatures (SPELEN10 1): all 15 live, attack and are cheered up (the Persknechten flee); every hunting goal of SPELEN10 1.3 can be done
 * where it is asked, with enough of them, never in a town or rest area, at most 8 of a kind per hall, the Lavasalamander only in halls 5/6;
 * loot and sets; the pets; the cast's models; the texts. Run: {@code runGameTestServer -Pgt=Z10WezensGameTests}.
 */
public class Z10WezensGameTests {
    private static final String B = "zone10_wezens";

    /** SPELEN10 1.3: kind, the area, how many must be able to live there at once. */
    private record Jacht(String wie, String soort, String gebied, int nodig) {
    }

    private static final List<Jacht> JACHT = List.of(new Jacht("hq02", "grotvleermuis", "zone10_glimgrot", 6), new Jacht("gl5", "grotvleermuis", "zone10_glimgrot", 8),
            new Jacht("on1", "grotvleermuis", "zone10_gal_12", 6), new Jacht("gl2", "kristalkruiper", "zone10_glimgrot", 6),
            new Jacht("vr4", "stofmot", "zone10_vergeten_rijk", 6), new Jacht("kk3", "boorkever", "zone10_kathedraal", 6),
            new Jacht("hq06", "boorknecht", "zone10_kathedraal", 6), new Jacht("gp1", "lavasalamander", "zone10_pers_buiten", 6),
            new Jacht("rq_rotsbok", "oude_bok", "zone10_flank_oost", 1));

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
        Spelers.zetLevel(p, 87);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Z10Wezen> T maak(GameTestHelper helper, String soort, Vec3 waar) {
        Entity e = Z10WezensCommando.maak(helper.getLevel(), soort, waar, 0, 87, false, EnumSet.noneOf(Affix.class));
        helper.assertTrue(e instanceof Z10Wezen, "made " + soort);
        return (T) e;
    }

    /** All 15 kinds at lv 87: real Vads, tables, texts; cheered up they stay a while and say their line; a Persknecht runs off and is gone. */
    @GuhTest(template = "empty", batch = B + "_afloop", timeoutTicks = 400)
    public static void afloop(GameTestHelper helper) {
        vloer(helper, 7);
        chunks(helper, true);
        ServerPlayer p = speler(helper, op(helper, 1, 6));
        Language taal = Language.getInstance();
        helper.assertTrue(new ArrayList<>(Z10WezensRegistry.SOORTEN.keySet()).equals(Z10Ids.WEZENS), "the 15 creatures in Z10Ids order: " + Z10WezensRegistry.SOORTEN.keySet());
        List<String> fout = new ArrayList<>();
        List<Z10Wezen> blij = new ArrayList<>(), knechten = new ArrayList<>();
        for (String soort : Z10Ids.WEZENS) {
            Z10Wezen w = maak(helper, soort, op(helper, 1, 1));
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(w.getType()).toString();
            eis(fout, soort + ": id " + id, id.equals("guhs:vr_zone10_mob_" + soort) && soort.equals(w.naam()));
            eis(fout, soort + ": lv 87, real Vads " + (int) w.maxVads(), w.mobLevel() == 87 && w.maxVads() > (soort.equals("grauwe_druppel") ? 100 : 700));
            eis(fout, soort + ": grey unless a Mika", w.ontvadst() != w.knecht());
            eis(fout, soort + ": loot tables", soort.equals("grauwe_druppel") ? w.lootTabel() == null
                    : LootTabellen.van(w.lootTabel()) != null && LootTabellen.van(w.lootTabel() + "_elite") != null);
            eis(fout, soort + ": name, tip and line", taal.has("entity.guhs." + id.substring(5)) && taal.has(Z10Wezen.KEY + "tip." + soort)
                    && taal.has(Z10Wezen.KEY + "tip." + soort + ".titel") && taal.has(Z10Wezen.KEY + "afloop." + soort + ".0.0"));
            w.krijgSchade(w.maxVads() * 2, p);
            eis(fout, soort + ": cheered up, alive", w.geplofd() && w.isAlive());
            (w.knecht() ? knechten : blij).add(w);
        }
        helper.assertTrue(knechten.size() == 4, "four Persknecht kinds flee: " + knechten.size());
        helper.assertTrue(fout.isEmpty(), fout.toString());
        helper.runAfterDelay(Z10Wezen.VLUCHT + 40, () -> {
            for (Z10Wezen w : blij) {
                helper.assertFalse(w.isRemoved(), w.naam() + ": still there, happy");
            }
            for (Z10Wezen w : knechten) {
                helper.assertTrue(w.isRemoved(), w.naam() + ": gone in a puff of smoke");
            }
            blij.forEach(Entity::discard);
            chunks(helper, false);
            helper.succeed();
        });
    }

    /** Every spot: in its own wild area and that area's height, never in a town / rest / boss area, at most 8 of a kind per area, the hunts. */
    @GuhTest(template = "empty", batch = B)
    public static void spawners(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        eis(fout, "regions", Z10WezensPlekken.REGIOS.size() >= 30 && Z10WezensSpawners.ALLE.size() >= 50);
        eis(fout, "placed on the real floors (spawnplekken.json)", Z10WezensPlekken.OP_DE_VLOER);
        for (Z10WezensPlekken.Regio r : Z10WezensPlekken.REGIOS) {
            BlockPos c = r.centrum();
            Z10WereldPlekken.Gebied g = r.grot() ? Z10WereldPlekken.gebied(c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5) : Z10WereldPlekken.gebied(c.getX() + 0.5, c.getZ() + 0.5);
            eis(fout, r.id() + " lies in " + r.gebied() + ": " + (g == null ? "-" : g.id()), g != null && g.id().equals(r.gebied()) && !g.veilig());
            eis(fout, r.id() + ": a cave band inside the area", !r.grot() || r.minY() < c.getY() && c.getY() < r.maxY() && g != null
                    && (g.kern().laag() == null || r.minY() >= g.kern().laag().minY() && r.maxY() <= g.kern().laag().maxY()));
            for (String s : r.wezens().keySet()) {
                eis(fout, r.id() + ": " + s + " is a kind", Z10WezensRegistry.SOORTEN.containsKey(s));
                if (s.equals("lavasalamander")) {
                    eis(fout, r.id() + ": the Lavasalamander only deep down (halls 5 and 6)", List.of("zone10_kathedraal", "zone10_gal_56", "zone10_pers_buiten").contains(r.gebied()));
                }
            }
        }
        for (Spawners.Spawner s : Z10WezensSpawners.ALLE) {
            eis(fout, s.id() + ": registered, short and in the hall", Spawners.van(s.id()) != null && s.straal() <= 12 && s.id().startsWith("z10wezens:zone10w_"));
            eis(fout, s.id() + ": levels 84-92", s.minLevel() >= 84 && s.maxLevel() <= 92);
        }
        for (Z10WereldPlekken.Gebied g : Z10WereldPlekken.GEBIEDEN) {
            for (String soort : Z10Ids.WEZENS) {
                int n = Z10WezensPlekken.tegelijk(soort, g.id());
                eis(fout, g.id() + ": at most 8 " + soort + " (" + n + ")", n <= 8);
            }
        }
        for (Jacht j : JACHT) {
            int n = Z10WezensPlekken.tegelijk(j.soort(), j.gebied());
            eis(fout, j.wie() + ": " + j.soort() + " in " + j.gebied() + " " + n + " < " + j.nodig(), n >= j.nodig());
        }
        // safe ground: towns, rest areas, the boss arenas and the empty mountain refuse every spawn
        for (String plek : List.of("zone10_onderdak", "zone10_steiger", "zone10_ploeghuis", "zone10_put", "zone10_koningslaan", "zone10_keukentje", "zone10_hartbrug",
                "zone10_reuzenbed", "zone10_pers_kade", "zone10_meterzaal", "zone10_grenspoort", "zone10_laatste_vuur")) {
            BlockPos b = Z10WereldPlekken.plek(plek);
            eis(fout, "no spawning at " + plek, b == null || Z10WezensSpawners.verboden(b));
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** The loot: the open pool (creatures) without the set pieces of bosses, dungeon and raid; the tables; set bonuses; texts and icons. */
    @GuhTest(template = "empty", batch = B)
    public static void buit(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Language taal = Language.getInstance();
        Set<String> pool = ZonePools.ids(10);
        eis(fout, "own pool " + pool.size(), pool.size() >= 10 && pool.containsAll(Z10Loot.STUT) && pool.containsAll(Z10Loot.SMOKKEL) && pool.containsAll(Z10Loot.ZOEM)
                && pool.containsAll(Z10Loot.WAPENS));
        for (List<String> nooit : List.of(Z10Loot.BERGWERK, Z10Loot.MIJNKONING, Z10Loot.PERSVILT_R, Z10Loot.PERSVILT_J, Z10Loot.PERSVILT_M)) {
            eis(fout, "not in the open pool: " + nooit, nooit.stream().noneMatch(pool::contains));
        }
        for (String t : List.of(Z10Loot.TABEL_BERGWERK, Z10Loot.TABEL_MIJNKONING, Z10Loot.persviltTabel(null), Z10Loot.persviltTabel("pluisjager"), "z10wezens:wapens")) {
            eis(fout, "table " + t, LootTabellen.van(t) != null && !LootTabellen.van(t).regels().isEmpty());
        }
        for (String id : Z10Loot.STUKKEN.keySet()) {
            eis(fout, id + ": base type, item, name", BasisTypes.van(id) != null && Z10WezensRegistry.ITEMS_PER_TYPE.containsKey(id) && taal.has("item.guhs.vr_zone10_mob_" + id)
                    && taal.has("vadsrijk.loot." + id));
        }
        for (String w : Z10Loot.WAPENS) {
            eis(fout, w + ": weapon", BasisTypes.van(w) != null && taal.has("item.guhs.vr_zone10_" + w) && Z10Loot.SPEC.containsKey(w));
        }
        eis(fout, "above zone 9 (helm)", BasisTypes.van("stuthelm").basis().get(Stat.VERDEDIGING) > BasisTypes.van("kafthelm").basis().get(Stat.VERDEDIGING));
        eis(fout, "set 2/4/6", Z10Sets.stats(2, 0, 0, 0, 0, 0).get(Stat.VERDEDIGING) == 17 && Z10Sets.stats(0, 0, 6, 0, 0, 0).get(Stat.ELEMENTSCHADE) == 8
                && Z10Sets.stats(0, 0, 0, 0, 0, 4).get(Stat.VADS) == 160 && Z10Sets.setVan("persviltjas_j").equals(Z10Sets.PERSVILT));
        for (String s : Z10Sets.SETS) {
            eis(fout, "set text " + s, taal.has(Z10Wezen.KEY + "set." + s) && taal.has(Z10Wezen.KEY + "set." + s + ".2"));
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }

    /** The five pets: registered with an always-on bonus and texts; the action gives them, the old word "glimwormpje" gives Lichtpitje. */
    @GuhTest(template = "empty", batch = B)
    public static void huisdieren(GameTestHelper helper) {
        ServerPlayer p = speler(helper, op(helper, 1, 1));
        Language taal = Language.getInstance();
        List<String> fout = new ArrayList<>();
        eis(fout, "five", Z10Huisdieren.HUISDIEREN.size() == 5);
        for (Huisdier h : Z10Huisdieren.HUISDIEREN) {
            eis(fout, h.id() + ": registered, bonus, texts", Huisdieren.van(h.id()) == h && AltijdBonus.van(h.id()) != null && taal.has(h.naamKey()) && taal.has(h.tekstKey())
                    && taal.has(h.bronKey()) && taal.has(AltijdBonus.tekstKey(h.id())));
        }
        var actie = QuestMotor.ACTIES.get(Z10Ids.ACTIE_HUISDIER);
        eis(fout, "action", actie != null);
        if (actie != null) {
            actie.accept(p, "glimwormpje");
            actie.accept(p, "mijnkanarie");
            eis(fout, "given: " + Huisdieren.bezit(p), Huisdieren.heeft(p, "lichtpitje") && Huisdieren.heeft(p, "mijnkanarie"));
        }
        eis(fout, "the name check: Lichtpitje, not Glimwormpje", "Lichtpitje".equals(taal.getOrDefault("vadsrijk.huisdier.lichtpitje.naam")));
        Huisdieren.reset(p);
        helper.assertTrue(fout.isEmpty(), fout.toString());
        helper.succeed();
    }

    /** The specials: the Kristalkruiper's shield, the dizzy Rotsrol (double), the soft echo (no damage), AFGEKEURD and the hug, the drill crew per player. */
    @GuhTest(template = "empty", batch = B + "_mech", timeoutTicks = 200)
    public static void mechanieken(GameTestHelper helper) {
        vloer(helper, 7);
        ServerLevel sl = helper.getLevel();
        ServerPlayer p = speler(helper, op(helper, 1, 4)), q = speler(helper, op(helper, 3, 4));
        List<String> fout = new ArrayList<>();
        BergWezens.Kristalkruiper k = maak(helper, "kristalkruiper", op(helper, 1, 1));
        k.setNoAi(true);
        float yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - k.getX()), p.getZ() - k.getZ()));
        k.setYRot(yaw);
        k.setYBodyRot(yaw);
        double v0 = k.vads();
        Schade.doe(new Schade.Klap(p, k, 100, nl.juiced.guhs.feature.vadsrijk.kern.Element.GEEN, Schade.Soort.MELEE, false, "test"));
        double open = v0 - k.vads();
        k.heal(k.maxVads());
        k.rolOp(sl);
        Schade.doe(new Schade.Klap(p, k, 100, nl.juiced.guhs.feature.vadsrijk.kern.Element.GEEN, Schade.Soort.MELEE, false, "test"));
        double dicht = v0 - k.vads();
        eis(fout, "shield from the front: " + open + " -> " + dicht, k.opgerold() && dicht < open * 0.5);
        BergWezens.Rotsrol r = maak(helper, "rotsrol", op(helper, -3, 1));
        r.setNoAi(true);
        BergWezens.Echootje e = maak(helper, "echootje", op(helper, 4, 1));
        e.setNoAi(true);
        float hp = p.getHealth();
        double vads = Spelers.data(p).vads;
        e.echo(sl, p);
        eis(fout, "the soft echo hurts nobody", e.echoos == 1 && Spelers.data(p).vads >= vads && p.getHealth() >= hp);
        Persknechten.AFGEKEURD.put(p.getUUID(), sl.getGameTime() + 60);
        eis(fout, "stamped", Persknechten.afgekeurd(p));
        eis(fout, "a hug takes it off", Persknechten.knuffel(q, p) && !Persknechten.afgekeurd(p));
        Persknechten.Boorknecht b = maak(helper, "boorknecht", op(helper, -4, 4));
        b.setNoAi(true);
        boolean voor = b.magDoel(p);
        Z10Stand.zet(p, Z10Ids.VLAG_HART, true);
        eis(fout, "the drill crew is gone for whoever coloured hall 5 back", voor && !b.magDoel(p) && !b.broadcastToPlayer(p) && b.magDoel(q));
        Questlog.wisAlles(p);
        helper.assertTrue(fout.isEmpty(), fout.toString());
        for (Entity x : List.of(k, r, e, b)) {
            x.discard();
        }
        helper.succeed();
    }

    /** The cast's own models: every role an entity type, the story's npc ids get theirs, the files are there. */
    @GuhTest(template = "empty", batch = B)
    public static void figuren(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        Language taal = Language.getInstance();
        eis(fout, "roles " + Z10Figuren.TYPES.keySet(), Z10Figuren.TYPES.size() >= 20 && Z10Figuren.SOORTEN.containsKey("drukduim_blij"));
        for (Map.Entry<String, String> e : Z10Figuren.ROL.entrySet()) {
            eis(fout, e.getKey() + " -> " + e.getValue(), e.getKey().startsWith("zone10_") && Z10Figuren.type(e.getKey()) != null);
        }
        for (String[] r : new String[][] {{"zone10_bikkel_rijk", "opa_gruis"}, {"zone10_emmentaler_na", "mika_boorploeg"}, {"zone10_drukduim_poort", "drukduim"}}) {
            eis(fout, "the story's second spot " + r[0], r[1].equals(Z10Figuren.rol(r[0])));
        }
        // the per-viewer hook: a rule hides one figure for one viewer only
        ServerPlayer kijker = GuhMockPlayer.of(helper);
        var f = Z10Figuren.type("zone10_drukduim_poort").create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        java.util.function.BiPredicate<ServerPlayer, String> regel = (q, npc) -> false;
        Z10Figuren.ZICHT.add(regel);
        try {
            eis(fout, "ZICHT hides a figure for a viewer", f != null && !f.broadcastToPlayer(kijker));
        } finally {
            Z10Figuren.ZICHT.remove(regel);
        }
        for (String rol : Z10Figuren.SOORTEN.keySet()) {
            for (String pad : List.of("/assets/guhs/geckolib/models/entity/vr_zone10_npc_" + rol + ".geo.json", "/assets/guhs/textures/entity/vr_zone10_npc_" + rol + ".png",
                    "/assets/guhs/geckolib/animations/entity/vr_zone10_npc_" + rol + ".animation.json")) {
                eis(fout, "file " + pad, Z10WezensGameTests.class.getResource(pad) != null);
            }
            eis(fout, rol + ": name", Z10Figuren.ALLEEN_MODEL.contains(rol) || taal.has("entity.guhs.vr_zone10_npc_" + rol));
        }
        for (String soort : Z10Ids.WEZENS) {
            for (String look : List.of(soort, soort + "_blij")) {
                eis(fout, "model " + look, Z10WezensGameTests.class.getResource("/assets/guhs/geckolib/models/entity/vadsrijk/zone10/wezens/" + look + ".geo.json") != null
                        && Z10WezensGameTests.class.getResource("/assets/guhs/textures/vadsrijk/zone10/wezens/" + look + ".png") != null);
            }
            eis(fout, "animations " + soort, Z10WezensGameTests.class.getResource("/assets/guhs/geckolib/animations/entity/vadsrijk/zone10/wezens/" + soort + ".animation.json") != null);
        }
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + fout);
        helper.succeed();
    }
}
