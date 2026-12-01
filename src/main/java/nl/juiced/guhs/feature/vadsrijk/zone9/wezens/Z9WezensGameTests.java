package nl.juiced.guhs.feature.vadsrijk.zone9.wezens;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.AltijdBonus;
import nl.juiced.guhs.feature.vadsrijk.huisdieren.Huisdieren;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klassen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.VadsrijkMob;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.Quest;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.npc.Quests;
import nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Z7Wezen;
import nl.juiced.guhs.feature.vadsrijk.zone9.Z9Ids;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9Blokken;
import nl.juiced.guhs.feature.vadsrijk.zone9.wereld.Z9WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.loot.Z9Loot;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.mob.BoekWezens;
import nl.juiced.guhs.feature.vadsrijk.zone9.wezens.mob.Z9Wezen;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone-9 creatures: they live, attack and are cheered up (never killed); every hunting goal can be done where the quest asks for it
 * (VERHAAL9 6.2), never inside a tale; on paper slabs; loot and pets; the models and animations are complete. Run:
 * {@code runGameTestServer -Pgt=Z9WezensGameTests}.
 */
public class Z9WezensGameTests {
    private static final String B = "z9_wezens";

    /** VERHAAL9 6.2: kind, the area the quests send you to, how many must be able to live there at once. */
    private record Jacht(String quest, String soort, String gebied, int nodig) {
    }

    private static final List<Jacht> JACHT = List.of(
            new Jacht("z9_do1_zzz", "doornrank", "z9_haag", 6), new Jacht("z9_gu2_geven", "kabouter", "z9_links", 6), new Jacht("z9_sn2_taart", "kabouter", "z9_links", 6),
            new Jacht("z9_ro1_kruimels", "slaapmutswolf", "z9_linkerrand", 6), new Jacht("z9_re1_draad", "inktvlek", "z9_inkt", 6),
            new Jacht("z9_rq_koets", "ezelsoor", "z9_rechts", 6), new Jacht("z9_rq_koets", "ezelsoor", "z9_rechterrand", 6),
            new Jacht("z9_la2_markies", "zetfoutje", "z9_rechts", 6), new Jacht("z9_le2_spiegelwater", "vouwvogel", "z9_vouw", 6));

    private static void vloer(GameTestHelper helper, int r) {
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(c.offset(x, 0, z), Z9Blokken.PAPIERGRAS.get().defaultBlockState(), 2);
                for (int y = 1; y <= 4; y++) {
                    sl.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    /** The test's chunks and their neighbours keep ticking (the fight leaves the test's own chunk). */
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
        Spelers.zetLevel(p, 82);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Z9Wezen> T maak(GameTestHelper helper, String soort, Vec3 waar, float yaw) {
        Entity e = Z9WezensCommando.maak(helper.getLevel(), soort, waar, yaw, 82, false, EnumSet.noneOf(Affix.class));
        helper.assertTrue(e instanceof Z9Wezen, "made " + soort);
        return (T) e;
    }

    /** All 7 kinds at lv 82: real Vads, tables, texts; cheered up they stay for a while, say their line and leave nothing behind. */
    @GuhTest(template = "empty", batch = B + "_afloop", timeoutTicks = 420)
    public static void afloop(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 7);
        chunks(helper, true);
        ServerPlayer p = speler(helper, op(helper, 1, 5));
        Language taal = Language.getInstance();
        helper.assertTrue(new ArrayList<>(Z9WezensRegistry.SOORTEN.keySet()).equals(Z9Ids.WEZENS), "the 7 creatures: " + Z9WezensRegistry.SOORTEN.keySet());
        List<Z9Wezen> alle = new ArrayList<>();
        for (String soort : Z9Ids.WEZENS) {
            Z9Wezen w = maak(helper, soort, op(helper, 1, 1), 0);
            helper.assertTrue(soort.equals(w.naam()) && w.mobLevel() == 82 && w.maxVads() > 1000 && w.ontvadst(), soort + ": lv 82, grey, real Vads, got " + w.maxVads());
            helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.getKey(w.getType()).toString().equals("guhs:vr_z9_mob_" + soort), soort + ": id");
            helper.assertTrue(LootTabellen.van(w.lootTabel()) != null && LootTabellen.van(w.lootTabel() + "_elite") != null, soort + ": loot tables");
            helper.assertTrue(taal.has("entity.guhs.vr_z9_mob_" + soort) && taal.has(Z9Wezen.KEY + "tip." + soort) && taal.has(Z9Wezen.KEY + "tip." + soort + ".titel")
                    && taal.has(Z9Wezen.KEY + "afloop." + soort + ".0.0"), soort + ": name, tip and line");
            w.krijgSchade(w.vads() + 1, p);
            helper.assertTrue(w.geplofd() && w.isAlive(), soort + ": cheered up, alive");
            alle.add(w);
        }
        helper.runAfterDelay(60, () -> {
            for (Z9Wezen w : alle) {
                helper.assertFalse(w.isRemoved(), w.naam() + ": still there, happy");
            }
            helper.assertTrue(sl.getEntitiesOfClass(net.minecraft.world.entity.Display.TextDisplay.class, p.getBoundingBox().inflate(24),
                    d -> d.entityTags().contains(Z9Wezen.ZIN_TAG)).size() >= 5, "they say something");
        });
        helper.runAfterDelay(340, () -> {   // (200 of their own ticks; their chunk may come in late)
            for (Z9Wezen w : alle) {
                helper.assertTrue(w.isRemoved(), w.naam() + ": went off");
            }
            helper.assertTrue(sl.getEntitiesOfClass(net.minecraft.world.entity.Display.TextDisplay.class, p.getBoundingBox().inflate(40),
                    d -> d.entityTags().contains(Z9Wezen.ZIN_TAG)).isEmpty(), "no line stays behind");
            chunks(helper, false);
            helper.succeed();
        });
    }

    /** Their specials: the yawn slows without hurting, the spat makes a blot, the donkey bucks behind it, the rest fights. */
    @GuhTest(template = "empty", batch = B + "_gevecht", timeoutTicks = 140)
    public static void gevecht(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 10);
        chunks(helper, true);
        Vec3 c = op(helper, 1, 1);
        ServerPlayer p = speler(helper, c.add(0, 0, 3)), q = speler(helper, c.add(6, 0, 3)), r = speler(helper, c.add(-6, 0, 3));
        BoekWezens.Slaapmutswolf wolf = maak(helper, "slaapmutswolf", c, 0);
        BoekWezens.Inktvlek vlek = maak(helper, "inktvlek", c.add(6, 0, 0), 0);
        BoekWezens.Ezelsoor ezel = maak(helper, "ezelsoor", c.add(-6, 0, 0), 0);
        for (Z9Wezen w : List.of(wolf, vlek, ezel)) {
            w.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        }
        double was = Spelers.vads(p);
        helper.runAfterDelay(3, () -> {
            wolf.gaap(sl, p);
            vlek.mik(sl, q);
            ezel.bok(sl, r);
        });
        helper.runAfterDelay(32, () -> {
            helper.assertTrue(wolf.gegaapt == 1 && wolf.aangestoken >= 1 && p.hasEffect(MobEffects.SLOWNESS), "a yawn is catching: " + wolf.aangestoken);
            helper.assertTrue(Spelers.vads(p) >= was - 1 || wolf.distanceTo(p) < 2.5, "... and does not hurt");
            helper.assertTrue(vlek.vlekken >= 1, "a blot: " + vlek.vlekken);
            helper.assertTrue(ezel.gebokt == 1 && Spelers.vads(r) < Spelers.maxVads(r), "the buck hits who stands behind it: " + ezel.gebokt);
            for (Z9Wezen w : List.of(wolf, vlek, ezel)) {
                w.discard();
            }
            for (String s : List.of("doornrank", "kabouter", "zetfoutje", "vouwvogel")) {   // (they really fight: somebody gets hurt)
                Z9Wezen w = maak(helper, s, c.add(0, 0, 1), 0);
                w.setTarget(p);
            }
            p.removeAllEffects();
            Spelers.data(p).vads = Spelers.maxVads(p);
        });
        helper.runAfterDelay(125, () -> {
            helper.assertTrue(nl.juiced.guhs.feature.vadsrijk.kern.Schade.LAATSTE.get(p.getUUID()) != null, "they hit");
            sl.getEntitiesOfClass(Z9Wezen.class, p.getBoundingBox().inflate(20)).forEach(Entity::discard);
            chunks(helper, false);
            helper.succeed();
        });
    }

    /** The looks: ten letters all occur, one in eight Vouwvogels is scorched (three mountains), always the same for the same creature. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void uiterlijk(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        Set<String> looks = new HashSet<>();
        int brand = 0;
        for (int i = 0; i < 400; i++) {
            BoekWezens.Zetfoutje z = Z9WezensRegistry.ZETFOUTJE.get().create(sl, EntitySpawnReason.COMMAND);
            z.setUUID(UUID.randomUUID());
            looks.add(z.look(false));
            looks.add(z.look(true));
            BoekWezens.Vouwvogel v = Z9WezensRegistry.VOUWVOGEL.get().create(sl, EntitySpawnReason.COMMAND);
            v.setUUID(UUID.randomUUID());
            looks.add(v.look(false));
            looks.add(v.look(true));
            brand += v.brand() ? 1 : 0;
            helper.assertTrue(v.berg() >= 0 && v.berg() <= 2 && v.look(true).equals(v.look(true)), "fixed looks");
        }
        helper.assertTrue(looks.size() == 20 + 2 + 1 + 3, "every look occurs: " + looks);
        helper.assertTrue(brand > 15 && brand < 110, "about one in eight: " + brand);
        for (String l : looks) {
            helper.assertTrue(Z9WezensGameTests.class.getResource("/assets/guhs/geckolib/models/entity/vadsrijk/zone9/wezens/" + l + ".geo.json") != null, "model " + l);
        }
        helper.succeed();
    }

    /** The numbers: the same curve and toughness as zone 7; weapons: all six styles. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 40)
    public static void balans(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        double z7 = 0, z9 = 0;
        int n7 = 0;
        for (var t : Z7WezensRegistry.SOORTEN.values()) {
            Z7Wezen w = (Z7Wezen) t.get().create(sl, EntitySpawnReason.COMMAND);
            w.stelIn(82, null, false, Set.of());
            if (!"vonkje".equals(w.naam())) {
                z7 += w.maxVads();
                n7++;
            }
        }
        for (var t : Z9WezensRegistry.SOORTEN.values()) {
            VadsrijkMob w = t.get().create(sl, EntitySpawnReason.COMMAND);
            w.stelIn(82, null, false, Set.of());
            z9 += w.maxVads();
            helper.assertTrue(w.vadsOp(82) / (1 + 0.03 * 52) * 2 < w.vadsOp(82), "the high-zone HP factor counts");
        }
        double f = (z9 / 7) / (z7 / n7);
        helper.assertTrue(f > 0.85 && f < 1.15, "the same toughness as zone 7 at the same level: x" + f);
        helper.assertTrue(Z9Loot.WAPENS.stream().map(w -> BasisTypes.van(w).klasse()).distinct().count() == 3 && new HashSet<>(Z9Loot.SPEC.values()).size() == 6, "weapons for all");
        helper.succeed();
    }

    /** Every hunting goal of zone 9 (the table of VERHAAL9 6.2, and what quests_z9.json really asks): the creature lives there, outside every tale. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void elkeWezenQuestKan(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (Jacht j : JACHT) {
            int n = Z9WezensSpawners.tegelijk(j.soort(), j.gebied());
            if (n < j.nodig()) {
                fout.add(j.quest() + ": " + n + " x " + j.soort() + " in " + j.gebied());
            }
        }
        int gelezen = 0;
        for (var q : Quests.alle().values()) {
            if (ZoneBoeken.zoneVan(q.id()) != 9) {
                continue;
            }
            for (var d : q.doelen()) {
                boolean buit = d.type() == Quest.Doel.Type.VERZAMEL && d.kans() > 0;
                if (!buit && d.type() != Quest.Doel.Type.OPVROLIJK && d.type() != Quest.Doel.Type.ELITE) {
                    continue;
                }
                gelezen++;
                String doel = buit ? d.bron().isEmpty() ? "*" : d.bron() : d.doel();
                boolean kan = Z9WezensPlekken.REGIOS.stream().anyMatch(r -> r.wezens().keySet().stream()
                        .anyMatch(s -> NpcHaken.pastMob(doel, "guhs:vr_z9_mob_" + s, r.gebied())));
                if (!kan) {
                    fout.add(q.id() + ": nothing spawns for " + doel);
                }
            }
        }
        com.mojang.logging.LogUtils.getLogger().info("[z9wezens] {} hunting goals in the quests, problems: {}", gelezen, fout);
        helper.assertTrue(fout.isEmpty(), String.join("; ", fout));
        helper.succeed();
    }

    /** Every spawn spot: in the zone, mostly in its own wild area and 8 outside every tale; nothing spawns on safe ground; levels 79-86. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void plekken(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (Z9WezensPlekken.Regio r : Z9WezensPlekken.REGIOS) {
            BlockPos c = r.centrum();
            if (!Z9WezensPlekken.inZone(c.getX() + 0.5, c.getY(), c.getZ() + 0.5) || r.minLevel() < 79 || r.maxLevel() > 86) {
                fout.add(r.id() + " zone / levels " + c.toShortString() + " " + r.minLevel() + "-" + r.maxLevel());
            }
            int goed = 0, alles = 0, verboden = 0;
            for (int dx = -r.straal(); dx <= r.straal(); dx += 2) {
                for (int dz = -r.straal(); dz <= r.straal(); dz += 2) {
                    if (dx * dx + dz * dz > r.straal() * r.straal()) {
                        continue;
                    }
                    alles++;
                    double x = c.getX() + dx + 0.5, z = c.getZ() + dz + 0.5;
                    Gebieden.Gebied g = Gebieden.op(x, c.getY(), z);
                    if (g != null && !g.stad() && g.id().equals(r.gebied()) && Z9WereldPlekken.sprookje(x, z, 8) == null) {
                        goed++;
                    }
                    if (Z9WereldPlekken.sprookje(x, z, 0) != null) {
                        verboden++;
                    }
                }
            }
            if (goed < alles * 0.7 || verboden > 0) {
                fout.add(r.id() + ": only " + goed + " of " + alles + " spots in wild " + r.gebied() + ", " + verboden + " in a tale");
            }
        }
        for (Z9WezensPlekken.Leider l : Z9WezensPlekken.LEIDERS) {
            double x = l.plek().getX() + 0.5, z = l.plek().getZ() + 0.5;
            if (Z9WereldPlekken.sprookje(x, z, 8) != null || Z9WezensPlekken.veiligPlek(x, z) || !Language.getInstance().has(Z9Wezen.KEY + "leider." + l.naam())) {
                fout.add("leader " + l.naam() + " at " + l.plek().toShortString());
            }
        }
        for (Z9WereldPlekken.Sprookje s : Z9WereldPlekken.SPROOKJES) {   // (safe ground: every tale and its margin, also for other zones' spawners)
            BlockPos m = new BlockPos(s.x(), s.y(), s.z());
            if (Spawners.VERBODEN.stream().noneMatch(t -> t.test(helper.getLevel(), m)) || !Z9WezensPlekken.veilig(s.x(), s.y(), s.z())) {
                fout.add(s.sleutel() + " is not safe");
            }
        }
        for (Spawners.Spawner s : Z9WezensSpawners.ALLE) {
            if (Spawners.van(s.id()) != s || s.grot()) {
                fout.add(s.id());
            }
        }
        helper.assertTrue(Z9WezensSpawners.maxTotaal() >= 80 && Z9WezensSpawners.maxTotaal() <= 140, "how many: " + Z9WezensSpawners.maxTotaal() + " " + Z9WezensSpawners.MAX_PER_GEBIED);
        com.mojang.logging.LogUtils.getLogger().info("[z9wezens] {}", Z9WezensSpawners.MAX_PER_GEBIED);
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + String.join("; ", fout));
        helper.succeed();
    }

    /** The ground: paper, letters and slabs with blades yes; ribbon, planks and leaves no. And they really spawn on a page of half steps. */
    @GuhTest(template = "empty", batch = B + "_grond", timeoutTicks = 60)
    public static void hoogte(GameTestHelper helper) {
        for (var b : List.of(Z9Blokken.PAPIERGRAS.get(), Z9Blokken.SPRIETPLAAT.get(), Z9Blokken.INKTLETTER.get(), Z9Blokken.PAPIER.get(), Blocks.GRASS_BLOCK)) {
            helper.assertTrue(Z9WezensSpawners.goedeBodem(b.defaultBlockState()), "ground: " + b);
        }
        for (var b : List.of(Z9Blokken.LINT.get(), Blocks.OAK_PLANKS, Blocks.STONE_BRICKS, Blocks.WHITE_WOOL, Blocks.OAK_LEAVES, Blocks.CAKE)) {
            helper.assertFalse(Z9WezensSpawners.goedeBodem(b.defaultBlockState()), "no ground: " + b);
        }
        // a curved page: full block, slab (plain), full block one higher, slab with blades...
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                int h = Math.floorDiv(x + 8, 4);
                for (int y = 0; y <= 9; y++) {
                    sl.setBlock(c.offset(x, y, z), y <= h ? Z9Blokken.PAPIERGRAS.get().defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                }
                int deel = Math.floorMod(x + 8, 4);
                if (deel >= 2) {   // the half step up
                    sl.setBlock(c.offset(x, h + 1, z), (z % 2 == 0 ? Z9Blokken.PAPIERGRAS_PLAAT.get() : Z9Blokken.SPRIETPLAAT.get()).defaultBlockState(), 2);
                }
            }
        }
        for (String s : Z9Ids.WEZENS) {   // each kind stands on the steps without being stuck
            for (int x : new int[] {-6, -5, 1, 2}) {
                VadsrijkMob m = Z9WezensRegistry.SOORTEN.get(s).get().create(sl, EntitySpawnReason.COMMAND);
                int deel = Math.floorMod(x + 8, 4);
                double y = c.getY() + Math.floorDiv(x + 8, 4) + 1 + (deel >= 2 ? 0.5 : 0);
                m.snapTo(c.getX() + x + 0.5, y + 1, c.getZ() + 0.5, 0, 0);
                helper.assertTrue(sl.noCollision(m), s + " fits on the half steps at x " + x);
            }
        }
        helper.succeed();
    }

    /** Gear: base types, items, tables, the zone pool (three classes, at least 12 pieces), texts. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 40)
    public static void buit(GameTestHelper helper) {
        Language taal = Language.getInstance();
        for (String id : Z9Loot.STUKKEN.keySet()) {
            helper.assertTrue(BasisTypes.van(id) != null && Z9WezensRegistry.ITEMS_PER_TYPE.containsKey(id) && taal.has("vadsrijk.loot." + id) && taal.has("vadsrijk.loot." + id + ".flavour.0")
                    && taal.has("item.guhs.vr_z9_mob_" + id) && ZonePools.zoneVan(id) == 9, "gear " + id + " zone " + ZonePools.zoneVan(id));
        }
        for (String w : Z9Loot.WAPENS) {
            helper.assertTrue(BasisTypes.van(w) != null && Z9WezensRegistry.WAPEN_ITEMS.containsKey(w) && taal.has("vadsrijk.z6wezens.spec." + Z9Loot.SPEC.get(w)) && taal.has("vadsrijk.loot." + w), w);
        }
        var pool = ZonePools.ids(9);
        helper.assertTrue(pool.containsAll(Z9Loot.KAFT) && pool.containsAll(Z9Loot.VOUW) && pool.containsAll(Z9Loot.INKT) && pool.containsAll(Z9Loot.WAPENS)
                && pool.containsAll(Z9Loot.SIERADEN), "the zone-9 pool: " + pool);
        helper.assertFalse(ZonePools.ids(7).stream().anyMatch(Z9Loot.STUKKEN::containsKey), "zone 7's pool is unchanged");
        for (String k : List.of(Klassen.RIDDER, Klassen.JAGER, Klassen.MAGIER)) {
            helper.assertTrue(ZonePools.voorZone(9, k).size() >= 20, "a pool per class");
        }
        helper.succeed();
    }

    /** The 2 pets: registered, a bonus and texts each, the quest action gives one; the worm turns its pages and burps. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 40)
    public static void huisdieren(GameTestHelper helper) {
        ServerPlayer p = speler(helper, op(helper, 1, 1));
        Language taal = Language.getInstance();
        var actie = QuestMotor.ACTIES.get(Z9Ids.ACTIE_HUISDIER);
        helper.assertTrue(Z9WezensRegistry.HUISDIEREN.stream().map(h -> h.id()).toList().equals(Z9Ids.HUISDIEREN) && actie != null, "2 pets and the action");
        for (String id : Z9Ids.HUISDIEREN) {
            helper.assertTrue(Huisdieren.van(id) != null && AltijdBonus.van(id) != null, id);
            for (String k : new String[] {"naam", "tekst", "bron", "altijd"}) {
                helper.assertTrue(taal.has("vadsrijk.huisdier." + id + "." + k), id + "." + k);
            }
            actie.accept(p, id);
            helper.assertTrue(Huisdieren.heeft(p, id), "z9_huisdier:" + id);
        }
        actie.accept(p, "bestaatniet");
        UUID u = UUID.randomUUID();
        Set<String> gelezen = new HashSet<>();
        int burp = 0;
        for (int i = 0; i < 40; i++) {
            String s = Voorlezen.volgende(u).getContents().toString();
            gelezen.add(s);
            burp += s.contains("burp") ? 1 : 0;
        }
        helper.assertTrue(burp >= 5, "it eats a comma now and then: " + burp);
        helper.assertTrue(!taal.has(Voorlezen.ZIN + 1) || gelezen.size() >= 33, "the whole story and a burp: " + gelezen.size());
        Voorlezen.vergeet(u);
        helper.succeed();
    }

    /** Every model, texture and animation the client asks for is in the jar, and the animations only move bones that exist. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void modellen(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        List<String> acties = List.of("idle", "loop", "aanval", "blij");
        for (String s : Z9Ids.WEZENS) {
            List<String> looks = new ArrayList<>();
            if (s.equals("zetfoutje")) {
                for (char l : BoekWezens.Zetfoutje.LETTERS.toCharArray()) {
                    looks.add("zetfoutje_" + l);
                }
            } else {
                looks.add(s);
            }
            for (String l : looks) {
                model(fout, "wezens/" + l, "wezens/" + s, acties, 100);
                model(fout, "wezens/" + l + "_blij", "wezens/" + s, acties, 100);
                er(fout, "textures/vadsrijk/zone9/wezens/" + l + "_elite.png");
            }
        }
        model(fout, "wezens/vouwvogel_brand", "wezens/vouwvogel", acties, 100);
        er(fout, "textures/vadsrijk/zone9/wezens/vouwvogel_brand_elite.png");
        for (String id : Z9Ids.HUISDIEREN) {
            model(fout, "wezens/huisdier_" + id, "wezens/huisdier_" + id, List.of("idle", "hop", "sprong"), 100);
        }
        for (String l : List.of("wolf", "wolf_oma", "wolf_leeg", "wolf_sjaal")) {
            model(fout, "bazen/" + l, "bazen/wolf", List.of("idle", "walk", "zit", "slaap", "blij", "aanval", "haaa", "nies", "hap", "stamp", "brei", "gooi", "knuffel", "schrik", "tsjie",
                    "toeter", "vfx_windup", "vfx_fase"), 190);
        }
        for (String l : List.of("dakstuk_wafel", "dakstuk_kaas", "dakstuk_peperkoek", "zakdoek", "kluwen")) {
            model(fout, "bazen/" + l, "bazen/" + l, List.of("idle", "open", "klop"), 20);
        }
        er(fout, "textures/gui/vr_z9_vlek.png");
        helper.assertTrue(fout.isEmpty(), String.join("; ", fout));
        helper.succeed();
    }

    private static void er(List<String> fout, String pad) {
        if (Z9WezensGameTests.class.getResource("/assets/guhs/" + pad) == null) {
            fout.add("missing " + pad);
        }
    }

    private static void model(List<String> fout, String naam, String anim, List<String> nodig, int max) {
        er(fout, "textures/vadsrijk/zone9/" + naam + ".png");
        JsonObject g = json(fout, "geckolib/models/entity/vadsrijk/zone9/" + naam + ".geo.json"), a = json(fout, "geckolib/animations/entity/vadsrijk/zone9/" + anim + ".animation.json");
        if (g == null || a == null) {
            return;
        }
        Set<String> bones = new HashSet<>();
        int n = 0;
        for (var b : g.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
            bones.add(b.getAsJsonObject().get("name").getAsString());
            JsonArray c = b.getAsJsonObject().getAsJsonArray("cubes");
            n += c == null ? 0 : c.size();
        }
        if (n == 0 || n >= max) {
            fout.add(naam + ": " + n + " boxes");
        }
        JsonObject anims = a.getAsJsonObject("animations");
        for (String k : nodig) {
            if (!anims.has(k)) {
                fout.add(anim + ": no animation " + k);
            }
        }
        for (var e : anims.entrySet()) {
            for (String bone : e.getValue().getAsJsonObject().getAsJsonObject("bones").keySet()) {
                if (!bones.contains(bone)) {
                    fout.add(naam + ": " + e.getKey() + " moves unknown " + bone);
                }
            }
        }
    }

    private static JsonObject json(List<String> fout, String pad) {
        try (InputStream in = Z9WezensGameTests.class.getResourceAsStream("/assets/guhs/" + pad)) {
            if (in == null) {
                fout.add("missing " + pad);
                return null;
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            fout.add(pad + ": " + e);
            return null;
        }
    }
}
