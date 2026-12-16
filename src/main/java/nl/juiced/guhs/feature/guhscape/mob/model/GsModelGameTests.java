package nl.juiced.guhs.feature.guhscape.mob.model;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtData;
import nl.juiced.guhs.feature.guhscape.gevecht.GsGevechtTick;
import nl.juiced.guhs.feature.guhscape.gevecht.GsSchade;
import nl.juiced.guhs.feature.guhscape.gevecht.GsTreffers;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.feature.guhscape.mob.GsGevecht;
import nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort;
import nl.juiced.guhs.feature.guhscape.skill.GsSkill;
import nl.juiced.guhs.feature.guhscape.skill.GsSkills;
import nl.juiced.guhs.feature.guhscape.skill.GsXp;
import nl.juiced.guhs.feature.guhscape.wereld.lader.GsSpawnRegister;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of agent monsters (golf 4; run with {@code -Pgt=GsModelGameTests}): the data loads without a problem for every spawn
 * id (stats, attacks with existing animations, textures, hidden bones that exist, an entity of the right type), a monster's melee
 * hit lands exactly on its raakTick (not before), and a peaceful animal never attacks on its own.
 */
public class GsModelGameTests {
    private static final String BATCH = "gs_monsters";

    @GuhTest(template = "empty", batch = BATCH + "_data", timeoutTicks = 200)
    public static void dataLaadtVoorAlleIds(GameTestHelper helper) {
        helper.assertTrue(GsModelData.fouten().isEmpty(), "gevechtsdata.json reads without problems: " + GsModelData.fouten());
        List<String> ids = GsModelData.spawnIds();
        helper.assertTrue(ids.size() >= 60, "all non-boss models and variants: " + ids.size());
        helper.assertTrue(ids.contains("rat") && ids.contains("reuzenspin") && ids.contains("koe_kalf") && ids.contains("mika_schurk_donkere_ridder")
                && ids.contains("bandiet_mika") && ids.contains("demon_grotere") && !ids.contains("draak_roetsnoet") && !ids.contains("demon_prutsel")
                && !ids.contains("takkenkroon") && !ids.contains("snotje"), "the expected ids (no bosses, no helpers): " + ids);
        ServerLevel level = helper.getLevel();
        List<String> mis = new ArrayList<>();
        int x = 0;
        for (String id : ids) {
            GsModelData.Variant v = GsModelData.spawn(id);
            if (v == null) {
                mis.add(id + ": no variant");
                continue;
            }
            GsMonsterSoort s = v.soort;
            if (s.stats().maxHp() <= 0 || s.aanvallen().isEmpty()) {
                mis.add(id + ": stats / attacks");
            }
            for (String a : new String[] {"idle", "loop", "dood"}) {
                if (!v.heeftAnim(a)) {
                    mis.add(id + ": no animation " + a);
                }
            }
            if (!bestaat("/assets/guhs/textures/entity/guhscape/" + v.texture)) {
                mis.add(id + ": no texture " + v.texture);
            }
            String geo = tekst("/assets/guhs/geckolib/models/entity/guhscape/" + v.model.id + ".geo.json");
            for (String bot : v.verborgen) {
                if (!geo.contains("\"name\": \"" + bot + "\"") && !geo.contains("\"name\":\"" + bot + "\"")) {
                    mis.add(id + ": hidden bone " + bot + " not in the geo");
                }
            }
            BlockPos t = helper.absolutePos(new BlockPos(1 + (x++ % 5), 1, 1));
            Entity e = GsSpawnRegister.maak(id, level, t);
            if (!(e instanceof GsModelMonster m) || m.soort() != s || !m.gsModel().equals(v.model.id)) {
                mis.add(id + ": the spawn register made " + e);
            } else if (m.gsBrein().soort != s || m.gsStats().gevechtsLevel() != s.stats().gevechtsLevel()) {
                mis.add(id + ": its brain");
            }
            if (e != null) {
                e.discard();
            }
        }
        helper.assertTrue(mis.isEmpty(), "every spawn id is complete: " + mis);
        helper.assertTrue(GsSpawnRegister.maak("bestaat_niet", level, helper.absolutePos(BlockPos.ZERO)) == null, "an unknown id: null");
        helper.succeed();
    }

    @GuhTest(template = "empty", batch = BATCH + "_raak", timeoutTicks = 200)
    public static void aanvalOpRaakTick(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        ServerLevel level = helper.getLevel();
        RandomSource oud = GsSchade.rnd;
        try {
            GsSchade.rnd = RandomSource.create(11);
            GsSkills.zetXp(p, GsSkill.LEVENSPUNTEN, GsXp.xpVoor(99));
            GsSpelerData.van(p).hp = 99;
            GsGevechtData.van(p).terugslaan = false;
            // the hill giant's club: raakTick 2 (the club comes down 1.2 s after the swing starts)
            GsModelMonster reus = GsModelMonsters.maak("heuvelreus", level, helper.absolutePos(new BlockPos(3, 1, 3)));
            helper.assertTrue(reus != null, "a hill giant");
            GsMonsterSoort.Aanval a = reus.soort().aanvallen().get(0);
            helper.assertTrue(a.raakTick() == 2 && a.anim().equals("aanval_melee") && !a.projectiel(), "its data attack: " + a);
            long nu = 50_000;
            int schade = 0;
            for (int poging = 0; poging < 40; poging++) {
                nu += 10;
                GsTreffers.landen(level, nu - 1);   // (a miss of an earlier try lands harmlessly)
                GsSpelerData.van(p).hp = 99;
                schade = reus.gsBrein().valAan(level, p, a, nu);
                if (schade > 0) {
                    break;
                }
            }
            helper.assertTrue(schade > 0, "a hit rolled");
            int hp = GsGevecht.hp(p);
            helper.assertTrue(hp == 99, "nothing yet at the start of the swing: " + hp);
            GsGevechtTick.naNpcs(level, nu + a.raakTick() - 1);
            helper.assertTrue(GsGevecht.hp(p) == 99, "nothing one tick before the raakTick: " + GsGevecht.hp(p));
            GsGevechtTick.naNpcs(level, nu + a.raakTick());
            helper.assertTrue(GsGevecht.hp(p) == 99 - schade, "the hit lands on the raakTick: " + GsGevecht.hp(p) + " / " + schade);
            helper.assertTrue(GsTreffers.open() == 0, "and nothing is left");
            reus.discard();
            // an old golf 3 monster still hits at once (raakTick 0): the test area's rat
            helper.assertTrue(nl.juiced.guhs.feature.guhscape.mob.GsMonsterSoort.RAT.aanvallen().get(0).raakTick() == 0, "golf 3 kinds unchanged");
        } finally {
            GsSchade.rnd = oud;
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        helper.succeed();
    }

    /** The user (2026-12-16): peaceful animals can be attacked (XP, loot), but never start a fight themselves. */
    @GuhTest(template = "empty", batch = BATCH + "_vredig", timeoutTicks = 200)
    public static void vredigDierValtNietUitZichzelfAan(GameTestHelper helper) {
        ServerPlayer p = GuhMockPlayer.of(helper);
        ServerLevel level = helper.getLevel();
        BlockPos plek = helper.absolutePos(new BlockPos(2, 1, 2));
        p.teleportTo(plek.getX() + 1.5, plek.getY(), plek.getZ() + 0.5);   // (right next to it)
        try {
            for (String id : new String[] {"eend", "meeuw", "ram", "kikker", "aap", "eendje", "reuzenkikker"}) {
                GsModelMonster d = GsModelMonsters.maak(id, level, plek);
                helper.assertTrue(d != null && d.vredig(), id + " is peaceful");
                helper.assertTrue(!d.soort().agressief() && d.gsAanvalbaar(p), id + ": never aggressive, but attackable");
                helper.assertTrue(d.gsVechtTerug(), id + ": hits back once attacked (all five have an attack in their data)");
                if (!id.equals("eendje") && !id.equals("reuzenkikker")) {
                    helper.assertTrue(!d.soort().loot().isEmpty(), id + ": loot from the data");
                }
                for (long t = 60_000; t < 60_020; t++) {   // (a player next to it, nobody hits it)
                    d.gsBrein().tick(level, t);
                }
                helper.assertTrue(GsTreffers.open() == 0, id + ": does not attack on its own");
                d.discard();
            }
            // koe and kip stay attackable (and hit back, like before)
            for (String id : new String[] {"koe", "koe_kalf", "kip"}) {
                GsModelMonster d = GsModelMonsters.maak(id, level, helper.absolutePos(new BlockPos(2, 1, 2)));
                helper.assertTrue(d != null && !d.vredig() && d.gsAanvalbaar(p) && d.gsVechtTerug() && !d.soort().agressief(),
                        id + ": attackable, not aggressive");
                d.discard();
            }
        } finally {
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        helper.succeed();
    }

    private static boolean bestaat(String pad) {
        try (InputStream in = GsModelGameTests.class.getResourceAsStream(pad)) {
            return in != null;
        } catch (Exception e) {
            return false;
        }
    }

    private static String tekst(String pad) {
        try (InputStream in = GsModelGameTests.class.getResourceAsStream(pad)) {
            return in == null ? "" : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}
