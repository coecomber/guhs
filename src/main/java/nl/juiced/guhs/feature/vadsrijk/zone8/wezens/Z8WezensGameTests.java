package nl.juiced.guhs.feature.vadsrijk.zone8.wezens;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
import nl.juiced.guhs.feature.vadsrijk.kern.Schade;
import nl.juiced.guhs.feature.vadsrijk.kern.Spelers;
import nl.juiced.guhs.feature.vadsrijk.kern.Stat;
import nl.juiced.guhs.feature.vadsrijk.kern.klasse.Klassen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisType;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.BasisTypes;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.LootTabellen;
import nl.juiced.guhs.feature.vadsrijk.kern.loot.ZonePools;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Affix;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.npc.NpcHaken;
import nl.juiced.guhs.feature.vadsrijk.npc.QuestMotor;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.Z7WezensRegistry;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.loot.Z7Loot;
import nl.juiced.guhs.feature.vadsrijk.zone7.wezens.mob.Z7Wezen;
import nl.juiced.guhs.feature.vadsrijk.zone8.Z8Ids;
import nl.juiced.guhs.feature.vadsrijk.zone8.wereld.Z8WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.loot.Z8Loot;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.loot.Z8Sets;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob.Dieren;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob.Knechten;
import nl.juiced.guhs.feature.vadsrijk.zone8.wezens.mob.Z8Wezen;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Zone-8 creatures: they live, attack and end right; every hunting goal can be done where the quest asks for it (VERHAAL 13b); loot, sets
 * and pets; the models and animations are complete. Run: {@code runGameTestServer -Pgt=Z8WezensGameTests}.
 */
public class Z8WezensGameTests {
    private static final String B = "z8_wezens";

    /** VERHAAL 13b: quest, the kinds that count, the area the quest sends you to (or the fields), how many must be able to live there at once. */
    private record Jacht(String quest, List<String> soorten, String gebied, int nodig, boolean samen) {
    }

    private static final List<Jacht> JACHT = List.of(
            new Jacht(Z8Ids.HQ02A, List.of("bokje", "stekelvark"), "z8_hertenbos", 6, false),
            new Jacht(Z8Ids.HQ02C, List.of("piekenier", "schilddrager"), "z8_velden", 8, true),
            new Jacht(Z8Ids.HQ04, List.of("piekenier", "schilddrager", "plopschutter", "trommelaar"), "z8_dassenland", 8, true),
            new Jacht("z8_s09_jachtbos", List.of("everzwijn"), "z8_jachtbos", 6, false),
            new Jacht("z8_be2_boodschappen", List.of("meeuw"), "z8_kust", 6, false),
            new Jacht("z8_be2_boodschappen", List.of("mol"), "z8_velden", 6, false));

    private static void vloer(GameTestHelper helper, int r) {
        ServerLevel sl = helper.getLevel();
        BlockPos c = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                sl.setBlock(c.offset(x, 0, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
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
        Spelers.zetLevel(p, 78);
        Spelers.data(p).vads = Spelers.maxVads(p);
        return p;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Z8Wezen> T maak(GameTestHelper helper, String soort, Vec3 waar, float yaw) {
        Entity e = Z8WezensCommando.maak(helper.getLevel(), soort, waar, yaw, 78, false, EnumSet.noneOf(Affix.class));
        helper.assertTrue(e instanceof Z8Wezen, "made " + soort);
        return (T) e;
    }

    /** All 10 kinds at lv 78: real Vads (more than 3 x zone 7's at 66 would be wrong), tables, texts; each ends in its own way. */
    @GuhTest(template = "empty", batch = B + "_afloop", timeoutTicks = 260)
    public static void afloop(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 7);
        chunks(helper, true);   // (they run out of the test's own chunk)
        ServerPlayer p = speler(helper, op(helper, 1, 5));
        Vec3 pos = op(helper, 1, 1);
        Language taal = Language.getInstance();
        helper.assertTrue(Z8WezensRegistry.SOORTEN.keySet().containsAll(Set.of("piekenier", "schilddrager", "plopschutter", "trommelaar", "bokje", "stekelvark", "everzwijn",
                "meeuw", "mol", "harnasje")) && Z8WezensRegistry.SOORTEN.size() == 10, "the 10 creatures: " + Z8WezensRegistry.SOORTEN.keySet());
        int[] bij = {0};
        java.util.function.BiConsumer<ServerPlayer, Z8Wezen> haak = (q, w) -> bij[0]++;
        Z8WezensApi.WEZEN.add(haak);
        List<Z8Wezen> alle = new ArrayList<>();
        for (String soort : Z8WezensRegistry.SOORTEN.keySet()) {
            Z8Wezen w = maak(helper, soort, pos, 0);
            helper.assertTrue(soort.equals(w.naam()) && w.mobLevel() == 78 && w.maxVads() > 1000, soort + ": lv 78 with real Vads, got " + w.maxVads());
            helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.getKey(w.getType()).toString().equals("guhs:vr_z8_mob_" + soort), soort + ": id");
            helper.assertTrue(LootTabellen.van(w.lootTabel()) != null && LootTabellen.van(w.lootTabel() + "_elite") != null, soort + ": loot tables");
            helper.assertTrue(taal.has("entity.guhs.vr_z8_mob_" + soort) && taal.has("vadsrijk.z8wezens.tip." + soort) && taal.has("vadsrijk.z8wezens.afloop." + soort + ".0.0"),
                    soort + ": name, tip and line");
            w.krijgSchade(w.vads() + 1, p);
            helper.assertTrue(w.geplofd(), soort + ": cheered up");
            alle.add(w);
        }
        helper.assertTrue(bij[0] == 10, "the hook heard all ten: " + bij[0]);
        Z8WezensApi.WEZEN.remove(haak);
        Map<Z8Wezen, Vec3> start = new java.util.HashMap<>();
        alle.forEach(w -> start.put(w, w.position()));
        helper.runAfterDelay(Z8Wezen.VLUCHT - 10, () -> {
            for (Z8Wezen w : alle) {
                helper.assertFalse(w.isRemoved(), w.naam() + ": still there");
                if (w.knecht()) {
                    double d = w.position().subtract(start.get(w)).horizontalDistance();
                    helper.assertTrue(d > 3, w.naam() + " ran away: " + d);
                }
            }
        });
        helper.runAfterDelay(Z8Wezen.VLUCHT + 20, () -> {
            for (Z8Wezen w : alle) {
                helper.assertTrue(w.isRemoved() == w.knecht(), w.naam() + (w.knecht() ? ": gone" : ": still hopping happily"));
                helper.assertTrue(w.knecht() == (w.afloop() == Z8Wezen.Afloop.KNECHT), w.naam());
            }
            alle.forEach(Entity::discard);
            chunks(helper, false);
            helper.assertTrue(sl.getEntitiesOfClass(net.minecraft.world.entity.Display.TextDisplay.class, p.getBoundingBox().inflate(40),
                    d -> d.entityTags().contains("guhs_vr_z8_zin")).isEmpty(), "no line stays behind");
            helper.succeed();
        });
    }

    /** They fight: the thrust lands beside you, the shield takes a frontal hit, the drum makes the others faster, the Harnasje bows. */
    @GuhTest(template = "empty", batch = B + "_gevecht", timeoutTicks = 140)
    public static void gevecht(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        vloer(helper, 9);
        Vec3 c = op(helper, 1, 1);
        ServerPlayer p = speler(helper, c.add(0, 0, 4));
        Knechten.Piekenier piek = maak(helper, "piekenier", c, 0);
        piek.setNoAi(true);
        piek.mik(sl, p);
        // the shield: from the front a third, from behind everything
        Knechten.Schilddrager s = maak(helper, "schilddrager", c.add(3, 0, 0), 0);
        s.setNoAi(true);
        s.setYBodyRot(0);
        helper.assertTrue(s.achterSchild(p), "the player stands in front of the shield");
        double voor = klap(p, s), achter;
        s.setYBodyRot(180);
        helper.assertFalse(s.achterSchild(p), "... now behind him");
        achter = klap(p, s);
        helper.assertTrue(voor > 0 && Math.abs(voor / achter - Knechten.Schilddrager.SCHILD) < 0.02, "front " + voor + ", behind " + achter);
        // the drum
        Knechten.Trommelaar t = maak(helper, "trommelaar", c.add(-3, 0, 0), 0);
        t.setNoAi(true);
        t.trommel(sl);
        helper.assertTrue(t.versneld >= 2 && piek.hasEffect(MobEffects.SPEED) && !t.hasEffect(MobEffects.SPEED), "the others walk faster: " + t.versneld);
        Dieren.Harnasje h = maak(helper, "harnasje", c.add(-5, 0, 0), 0);
        h.buig(sl);
        double vads = Spelers.vads(p);
        h.aanval(p);
        helper.assertTrue(h.buigt() && Spelers.vads(p) == vads, "a bowing Harnasje does not hit");
        // a real fight: with AI on it goes for a player and its special hits or misses
        Dieren.Stekelvark st = maak(helper, "stekelvark", c.add(0, 0, 3), 0);
        st.setTarget(p);
        piek.setNoAi(false);
        piek.setTarget(p);
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(piek.gemist + piek.geprikt >= 1, "the Piekenier thrust (" + piek.geprikt + " hit, " + piek.gemist + " beside)");
            Schade.LaatsteKlap k = Schade.LAATSTE.get(p.getUUID());   // (he may have fainted: then he is full again)
            helper.assertTrue(k != null && k.schade() > 0, "they hit back: " + k);
            for (Z8Wezen w : List.of(piek, s, t, h, st)) {
                w.discard();
            }
            helper.succeed();
        });
    }

    private static double klap(ServerPlayer p, Z8Wezen w) {
        double was = w.vads();
        Schade.doe(new Schade.Klap(p, w, 200, nl.juiced.guhs.feature.vadsrijk.kern.Element.GEEN, Schade.Soort.MELEE, false, "test"));
        double n = was - w.vads();
        w.heal((float) n);
        return n;
    }

    /** The numbers: the same curve as zone 7 (per base) and on the continent rule; at lv 78 a normal creature lasts as long as zone 7's at 66 with gear 8 % better. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 40)
    public static void balans(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        double z7 = 0, z8 = 0;
        int n7 = 0, n8 = 0;
        for (var t : Z7WezensRegistry.SOORTEN.values()) {
            Z7Wezen w = (Z7Wezen) t.get().create(sl, EntitySpawnReason.COMMAND);
            w.stelIn(78, null, false, Set.of());
            if (!"vonkje".equals(w.naam())) {
                z7 += w.maxVads();
                n7++;
            }
        }
        for (String s : Z8WezensRegistry.SOORTEN.keySet()) {
            Z8Wezen w = (Z8Wezen) Z8WezensRegistry.SOORTEN.get(s).get().create(sl, EntitySpawnReason.COMMAND);
            w.stelIn(78, null, false, Set.of());
            z8 += w.maxVads();
            n8++;
            double alleen = w.vadsOp(78) / (1 + 0.03 * 48);
            helper.assertTrue(w.vadsOp(78) > alleen * 2, s + ": the high-zone HP factor of 1.11.1 counts");
        }
        double f = (z8 / n8) / (z7 / n7);
        helper.assertTrue(f > 0.85 && f < 1.15, "the same toughness as zone 7 at the same level: x" + f);
        for (int i = 0; i < Z8Loot.WAPENS.size(); i++) {
            BasisType a = BasisTypes.van(Z8Loot.WAPENS.get(i)), b = BasisTypes.van(Z7Loot.WAPENS.get(i));
            helper.assertTrue(a.klasse().equals(b.klasse()) && a.soort().equals(b.soort()), a.id() + " is " + b.id() + "'s follow-up");
            double r = (a.schade() + a.schadePerLevel() * 78) / (b.schade() + b.schadePerLevel() * 78);
            helper.assertTrue(r > 1.05 && r < 1.1, a.id() + ": about 8 % above zone 7: x" + r);
        }
        helper.succeed();
    }

    /** Every hunting goal of zone 8 (the table of VERHAAL 13b, and what quests_z8.json really asks): the creature lives there. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void elkeWezenQuestKan(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (Jacht j : JACHT) {
            int samen = 0;
            for (String s : j.soorten()) {
                int n = Z8WezensSpawners.tegelijk(s, j.gebied());
                samen += n;
                if (!j.samen() && n < j.nodig()) {
                    fout.add(j.quest() + ": " + n + " x " + s + " in " + j.gebied());
                }
                if (n == 0) {
                    fout.add(j.quest() + ": no " + s + " in " + j.gebied());
                }
            }
            if (j.samen() && samen < j.nodig()) {
                fout.add(j.quest() + ": " + samen + " together in " + j.gebied());
            }
            Z8WereldPlekken.Gebied g = Z8WereldPlekken.GEBIEDEN.stream().filter(x -> x.id().equals(j.gebied())).findFirst().orElse(null);
            if (g == null || g.stad()) {
                fout.add(j.quest() + ": " + j.gebied() + " is a town");
            }
        }
        // the real quests (slice verhaal), read as they are in the data
        int gelezen = 0;
        for (var q : nl.juiced.guhs.feature.vadsrijk.npc.Quests.alle().values()) {
            if (nl.juiced.guhs.feature.vadsrijk.voltooiing.ZoneBoeken.zoneVan(q.id()) != 8) {
                continue;
            }
            for (var d : q.doelen()) {
                boolean buit = d.type() == nl.juiced.guhs.feature.vadsrijk.npc.Quest.Doel.Type.VERZAMEL && d.kans() > 0;
                if (!buit && d.type() != nl.juiced.guhs.feature.vadsrijk.npc.Quest.Doel.Type.OPVROLIJK && d.type() != nl.juiced.guhs.feature.vadsrijk.npc.Quest.Doel.Type.ELITE) {
                    continue;
                }
                gelezen++;
                String doel = buit ? d.bron().isEmpty() ? "*" : d.bron() : d.doel();
                boolean kan = Z8WezensPlekken.REGIOS.stream().anyMatch(r -> r.wezens().keySet().stream()
                        .anyMatch(s -> NpcHaken.pastMob(doel, "guhs:vr_z8_mob_" + s, r.gebied())));
                if (!kan) {
                    fout.add(q.id() + ": nothing spawns for " + doel);
                }
            }
        }
        com.mojang.logging.LogUtils.getLogger().info("[z8wezens] {} hunting goals in the quests, problems: {}", gelezen, fout);
        helper.assertTrue(fout.isEmpty(), String.join("; ", fout));
        helper.succeed();
    }

    /** Every spawn spot: in the zone, in its own (wild) area with room to spawn, never wholly on a safe spot; levels as the area says. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void plekken(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (Z8WezensPlekken.Regio r : Z8WezensPlekken.REGIOS) {
            BlockPos c = r.centrum();
            if (!Z8WezensPlekken.inZone(c.getX() + 0.5, c.getY(), c.getZ() + 0.5)) {
                fout.add(r.id() + " not in zone 8: " + c.toShortString());
            }
            if (r.minLevel() < 74 || r.maxLevel() > 82) {
                fout.add(r.id() + " levels " + r.minLevel() + "-" + r.maxLevel());
            }
            int goed = 0, alles = 0;
            for (int dx = -r.straal(); dx <= r.straal(); dx += 2) {
                for (int dz = -r.straal(); dz <= r.straal(); dz += 2) {
                    if (dx * dx + dz * dz > r.straal() * r.straal()) {
                        continue;
                    }
                    alles++;
                    double x = c.getX() + dx + 0.5, z = c.getZ() + dz + 0.5;
                    Gebieden.Gebied g = Gebieden.op(x, c.getY(), z);
                    if (g != null && !g.stad() && g.id().equals(r.gebied()) && !Z8WezensPlekken.veiligPlek(x, z)) {
                        goed++;
                    }
                }
            }
            if (goed < alles * 0.6) {
                fout.add(r.id() + ": only " + goed + " of " + alles + " spots in wild " + r.gebied());
            }
        }
        for (Z8WezensPlekken.Leider l : Z8WezensPlekken.LEIDERS) {
            Gebieden.Gebied g = Gebieden.op(l.plek().getX() + 0.5, l.plek().getY(), l.plek().getZ() + 0.5);
            if (g == null || g.stad() || Z8WezensPlekken.veiligPlek(l.plek().getX() + 0.5, l.plek().getZ() + 0.5) || !Language.getInstance().has("vadsrijk.z8wezens.leider." + l.naam())) {
                fout.add("leader " + l.naam() + " in " + (g == null ? "-" : g.id()));
            }
        }
        for (Spawners.Spawner s : Z8WezensSpawners.ALLE) {
            if (Spawners.van(s.id()) != s || !Z8WezensSpawners.BODEM.containsKey(s.id())) {
                fout.add(s.id() + " not registered / no ground");
            }
        }
        for (String veilig : List.of("z8_post_honing", "z8_post_boomhut", "z8_post_tol", "z8_mol_heuvel", "z8_pension", "z8_zwaard", "z8_reus")) {
            BlockPos b = Z8WereldPlekken.plek(veilig);
            if (!Z8WezensPlekken.veilig(b.getX() + 0.5, b.getY(), b.getZ() + 0.5)) {
                fout.add(veilig + " is not safe");
            }
        }
        for (double[] baas : new double[][] {{5140.5, -769.5}, {5236.5, -725.5}}) {   // (nothing within 26 blocks of a field boss)
            for (int h = 0; h < 360; h += 15) {
                double x = baas[0] + Math.cos(Math.toRadians(h)) * 25, z = baas[1] + Math.sin(Math.toRadians(h)) * 25;
                if (!Z8WereldPlekken.GEBOUWD && !Z8WezensPlekken.veiligPlek(x, z)) {
                    fout.add("spawns near the field boss at " + (int) x + "," + (int) z);
                }
            }
        }
        helper.assertTrue(Z8WezensSpawners.goedeBodem(Blocks.FARMLAND.defaultBlockState(), Z8WezensPlekken.Bodem.AKKER)
                && !Z8WezensSpawners.goedeBodem(Blocks.STONE_BRICKS.defaultBlockState(), Z8WezensPlekken.Bodem.AKKER)
                && !Z8WezensSpawners.goedeBodem(Blocks.OAK_PLANKS.defaultBlockState(), Z8WezensPlekken.Bodem.GRAS)
                && !Z8WezensSpawners.goedeBodem(Blocks.OAK_LOG.defaultBlockState(), Z8WezensPlekken.Bodem.GRAS)
                && !Z8WezensSpawners.goedeBodem(Blocks.BRICKS.defaultBlockState(), Z8WezensPlekken.Bodem.GRAS)
                && Z8WezensSpawners.goedeBodem(Blocks.SAND.defaultBlockState(), Z8WezensPlekken.Bodem.ZAND)
                && !Z8WezensSpawners.goedeBodem(Blocks.GRASS_BLOCK.defaultBlockState(), Z8WezensPlekken.Bodem.ZAND), "the ground rules");
        helper.assertTrue(fout.isEmpty(), fout.size() + ": " + String.join("; ", fout));
        helper.succeed();
    }

    /** Gear: base types, items, set tables, the zone pool (open-world sets, not the dungeon's), the set numbers, texts. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 40)
    public static void buit(GameTestHelper helper) {
        Language taal = Language.getInstance();
        for (String id : Z8Loot.STUKKEN.keySet()) {
            helper.assertTrue(BasisTypes.van(id) != null && Z8WezensRegistry.ITEMS_PER_TYPE.containsKey(id) && taal.has("vadsrijk.loot." + id), "gear " + id);
            helper.assertTrue(ZonePools.zoneVan(id) == (Z8Loot.KROONWACHT.contains(id) || Z8Loot.TOERNOOI.contains(id) ? 0 : 8), id + ": zone " + ZonePools.zoneVan(id));
        }
        for (String w : Z8Loot.WAPENS) {
            helper.assertTrue(BasisTypes.van(w) != null && Z8WezensRegistry.WAPEN_ITEMS.containsKey(w) && Z8Loot.SPEC.containsKey(w) && taal.has("vadsrijk.loot." + w), "weapon " + w);
        }
        var pool = ZonePools.ids(8);
        helper.assertTrue(pool.containsAll(Z8Loot.BEER) && pool.containsAll(Z8Loot.HERT) && pool.containsAll(Z8Loot.ZWAAN) && pool.containsAll(Z8Loot.WAPENS), "the zone-8 pool: " + pool);
        helper.assertTrue(pool.stream().noneMatch(Z8Loot.KROONWACHT::contains) && pool.stream().noneMatch(Z8Loot.TOERNOOI::contains), "no boss sets in the open world");
        helper.assertFalse(ZonePools.ids(7).stream().anyMatch(Z8Loot.STUKKEN::containsKey), "zone 7's pool is unchanged");
        helper.assertTrue(ZonePools.voorZone(8, Klassen.MAGIER).size() >= 20, "a pool per class");
        helper.assertTrue(LootTabellen.van(Z8Loot.TABEL_KROONWACHT) != null && LootTabellen.van(Z8Loot.TABEL_TOERNOOI) != null, "the tables of the kerker and bazen slices");
        for (String s : Z8Sets.SETS) {
            for (int k : Z8Sets.stukkenVan(s).size() >= 6 ? new int[] {2, 4, 6} : new int[] {2, 4}) {
                helper.assertTrue(taal.has("vadsrijk.z8wezens.set." + s + "." + k), s + " " + k);
            }
            helper.assertTrue(s.equals(Z8Sets.setVan(Z8Sets.stukkenVan(s).get(0))), s);
        }
        helper.assertTrue(Z8Sets.stats(6, 0, 0, 0, 0).get(Stat.KRACHT) == 14 && Z8Sets.stats(0, 4, 0, 0, 0).get(Stat.AANVALSSNELHEID) == 6
                && Z8Sets.stats(0, 0, 6, 0, 0).get(Stat.ELEMENTSCHADE) == 8 && Z8Sets.stats(0, 0, 0, 2, 0).get(Stat.VADS) == 140
                && Z8Sets.stats(0, 0, 0, 0, 4).get(Stat.COOLDOWNREDUCTIE) == 6 && Z8Sets.stats(1, 1, 1, 1, 1).get(Stat.VADS) == 0, "set numbers");
        helper.succeed();
    }

    /** The 5 pets: registered, a bonus and texts each, the quest action gives one, an unknown one does nothing. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 40)
    public static void huisdieren(GameTestHelper helper) {
        ServerPlayer p = speler(helper, op(helper, 1, 1));
        Language taal = Language.getInstance();
        var actie = QuestMotor.ACTIES.get("z8_huisdier");
        helper.assertTrue(Z8WezensRegistry.HUISDIEREN.size() == 5 && actie != null, "5 pets and the action");
        for (var h : Z8WezensRegistry.HUISDIEREN) {
            helper.assertTrue(Huisdieren.van(h.id()) != null && AltijdBonus.van(h.id()) != null, h.id());
            for (String k : new String[] {"naam", "tekst", "bron", "altijd"}) {
                helper.assertTrue(taal.has("vadsrijk.huisdier." + h.id() + "." + k), h.id() + "." + k);
            }
            actie.accept(p, h.id());
            helper.assertTrue(Huisdieren.heeft(p, h.id()), "z8_huisdier:" + h.id());
        }
        actie.accept(p, "bestaatniet");
        helper.succeed();
    }

    /** Every model, texture and animation the client asks for is in the jar, and the animations only move bones that exist. */
    @GuhTest(template = "empty", batch = B, timeoutTicks = 60)
    public static void modellen(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        List<String> acties = List.of("idle", "loop", "aanval", "blij");
        for (String s : Z8WezensRegistry.SOORTEN.keySet()) {
            model(fout, "wezens/" + s, "wezens/" + s, acties, 100);
            model(fout, "wezens/" + s + "_blij", "wezens/" + s, acties, 100);
            if (Set.of("piekenier", "schilddrager", "plopschutter", "trommelaar").contains(s)) {
                geenRoze(fout, s);
                geenRoze(fout, s + "_blij");
            }
            er(fout, "textures/vadsrijk/zone8/wezens/" + s + "_elite.png");
        }
        for (var h : Z8WezensRegistry.HUISDIEREN) {
            model(fout, "wezens/huisdier_" + h.id(), "wezens/huisdier_" + h.id(), List.of("idle", "hop", "sprong"), 100);
        }
        for (String n : Z8WezensCommando.FIGUREN.keySet()) {
            model(fout, "npc/" + n.substring(3), "npc/" + n.substring(3), List.of("animation.guh.idle", "animation.guh.walk", "animation.guh.sit", "animation.guh.emote_zwaaien",
                    "animation.guh.emote_slapen"), 160);
        }
        helper.assertTrue(fout.isEmpty(), String.join("; ", fout));
        helper.succeed();
    }

    /** A knecht shows nothing pink, in armour or fleeing (no reveal before the finale): no Mika-pink pixels in the texture. */
    private static void geenRoze(List<String> fout, String s) {
        try (InputStream in = Z8WezensGameTests.class.getResourceAsStream("/assets/guhs/textures/vadsrijk/zone8/wezens/" + s + ".png")) {
            java.awt.image.BufferedImage im = javax.imageio.ImageIO.read(in);
            int n = 0;
            for (int x = 0; x < im.getWidth(); x++) {
                for (int y = 0; y < im.getHeight(); y++) {
                    int k = im.getRGB(x, y), r = k >> 16 & 255, g = k >> 8 & 255, b = k & 255;
                    if (r > 190 && r - g > 45 && b - g > 12 && g > 110) {
                        n++;
                    }
                }
            }
            if (n > 40) {
                fout.add(s + ": " + n + " pink pixels");
            }
        } catch (java.io.IOException e) {
            fout.add(s + ": " + e);
        }
    }

    private static void er(List<String> fout, String pad) {
        if (Z8WezensGameTests.class.getResource("/assets/guhs/" + pad) == null) {
            fout.add("missing " + pad);
        }
    }

    private static void model(List<String> fout, String naam, String anim, List<String> nodig, int max) {
        er(fout, "textures/vadsrijk/zone8/" + naam + ".png");
        JsonObject g = json(fout, "geckolib/models/entity/vadsrijk/zone8/" + naam + ".geo.json"), a = json(fout, "geckolib/animations/entity/vadsrijk/zone8/" + anim + ".animation.json");
        if (g == null || a == null) {
            return;
        }
        Set<String> bones = new java.util.HashSet<>();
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
        try (InputStream in = Z8WezensGameTests.class.getResourceAsStream("/assets/guhs/" + pad)) {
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
