package nl.juiced.guhs.feature.vadsrijk.npc;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.juiced.guhs.feature.vadsrijk.kern.Gebieden;
import nl.juiced.guhs.feature.vadsrijk.kern.mob.Spawners;
import nl.juiced.guhs.feature.vadsrijk.zone7.verhaal.Z7VerhaalPlekken;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * 1.11.4: every quest that asks for creatures (or for something they drop) can be done: there is a spawner of that kind / in that area
 * outside the locked Hart van de Centrale, and every zone-7 spawner can spawn at all. Plus: an NPC in the grass can be clicked
 * ({@link NpcKlik}). Run: {@code runGameTestServer -Pgt=VadsrijkQuestWezensGameTests}.
 */
public class VadsrijkQuestWezensGameTests {
    private static final String B = "vadsrijk_questwezens";

    private static String type(Spawners.Spawner s) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(s.type().get()).toString();
    }

    /** The non-town areas this spawner can put its mobs in (a coarse grid over its circle). */
    private static List<String> gebieden(Spawners.Spawner s) {
        List<String> uit = new ArrayList<>();
        int r = s.straal(), stap = Math.max(1, r / 3);
        for (int dx = -stap * 3; dx <= stap * 3; dx += stap) {
            for (int dz = -stap * 3; dz <= stap * 3; dz += stap) {
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                BlockPos c = s.centrum();
                Gebieden.Gebied g = Gebieden.op(c.getX() + dx + 0.5, s.grot() ? (s.minY() + s.maxY()) / 2.0 : c.getY(), c.getZ() + dz + 0.5);
                if (g != null && !g.stad() && !uit.contains(g.id())) {
                    uit.add(g.id());
                }
            }
        }
        return uit;
    }

    @GuhTest(template = "empty", batch = B, timeoutTicks = 200)
    public static void elkeWezenQuestKan(GameTestHelper helper) {
        List<String> fout = new ArrayList<>();
        for (Quest q : Quests.alle().values()) {
            for (Quest.Doel d : q.doelen()) {
                boolean buit = d.type() == Quest.Doel.Type.VERZAMEL && d.kans() > 0;
                if (!buit && d.type() != Quest.Doel.Type.OPVROLIJK && d.type() != Quest.Doel.Type.ELITE) {
                    continue;
                }
                String doel = buit ? d.bron().isEmpty() ? "*" : d.bron() : d.doel();
                if (doel.contains("vr_zone10_baas_bergeshart")) {
                    continue;   // z10-wezens: the victim fight of hq06 is started by the story (zone10_hart:start), no spawner
                }
                boolean kan = Spawners.alle().stream().filter(s -> !s.id().startsWith("test:") && !s.id().startsWith("z7kerker:")
                                && !s.id().startsWith("z8kerker:") && !s.id().startsWith("z8raid:")
                                && !s.id().startsWith("zone10kerker:") && !s.id().startsWith("z10kerker:") && !s.id().startsWith("zone10raid:")
                                && !s.id().startsWith("z10raid:"))   // z10-wezens: zone 10's dungeon and raid as zone 8's
                        .anyMatch(s -> doel.equals("*") || gebieden(s).stream().anyMatch(g -> NpcHaken.pastMob(doel, type(s), g)));
                if (!kan) {
                    fout.add(q.id() + ": nothing spawns for " + doel);
                }
            }
        }
        com.mojang.logging.LogUtils.getLogger().info("[questwezens] {} problems: {}", fout.size(), fout);
        helper.assertTrue(fout.isEmpty(), String.join("; ", fout));
        helper.succeed();
    }

    /** The silent streets: cave mode on street level, in their own area, and each tracker group only names streets that have the kind. */
    @GuhTest(template = "empty", batch = B)
    public static void stilleStraten(GameTestHelper helper) {
        int n = 0;
        for (Spawners.Spawner s : Spawners.alle()) {
            if (s.id().startsWith("z7wezens:z7w_straat_")) {
                n++;
                helper.assertTrue(s.grot() && s.minY() >= 62 && s.maxY() <= 66, s.id() + ": on the street, never on a roof");
                helper.assertTrue(gebieden(s).stream().allMatch(g -> g.startsWith("z7_stil_")), s.id() + ": in its street: " + gebieden(s));
            }
            if (s.id().startsWith("z7wezens:")) {
                helper.assertFalse(gebieden(s).isEmpty(), s.id() + ": its whole circle is in the safe town, nothing can spawn");
            }
        }
        helper.assertTrue(n >= 14, "street spawners: " + n);
        Z7VerhaalPlekken.GEBIED_KEUZE.forEach((groep, straten) -> {
            String soort = groep.equals("z7_poetsers") ? "automaat_poetser" : groep.equals("z7_bezorgers") ? "automaat_bezorger"
                    : groep.equals("z7_dempers") ? "demper" : "automaat";
            for (String st : straten) {
                helper.assertTrue(Spawners.alle().stream().anyMatch(s -> type(s).startsWith("guhs:vr_z7_mob_" + soort) && gebieden(s).contains(st)),
                        groep + ": " + st + " has no " + soort);
                helper.assertTrue(QuestPlek.pos(null, "gebied:" + st) != null && QuestPlek.pos(null, "gebied:" + groep) != null, st + ": tracker spot");
            }
        });
        String veer = Quests.van("z7_hq03_raderstation").doelen().get(1).bron();
        helper.assertTrue(NpcHaken.pastMob(veer, "guhs:vr_z7_mob_automaat_poetser", "z7_stil_ertsplein")
                && NpcHaken.pastMob(veer, "guhs:vr_z7_mob_automaat_bezorger", "")
                && !NpcHaken.pastMob(veer, "guhs:vr_z7_mob_demper", "z7_stil_ertsplein"), "the gear springs drop from Poetsers and Bezorgers");
        String demper = Quests.van("z7_hq02_stille_bevel").doelen().get(3).doel();
        for (String k : new String[] {"", "_toeteraar", "_rookguh", "_posterplakker"}) {
            helper.assertTrue(NpcHaken.pastMob(demper, "guhs:vr_z7_mob_demper" + k, ""), "every kind of Demper counts: " + k);
        }
        helper.succeed();
    }

    /** An NPC in grass is found through it; not through a wall, not when looking past it, not behind a button. */
    @GuhTest(template = "empty", batch = B)
    public static void npcInHetGras(GameTestHelper helper) {
        ServerLevel sl = helper.getLevel();
        BlockPos gras = helper.absolutePos(new BlockPos(1, 2, 3));
        for (int z = -4; z <= 2; z++) {
            for (int x = -1; x <= 1; x++) {
                sl.setBlock(gras.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                for (int y = 0; y <= 2; y++) {
                    sl.setBlock(gras.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        sl.setBlock(gras, Blocks.SHORT_GRASS.defaultBlockState(), 2);
        RijkGuh g = NpcRegistry.GUH.get().create(sl, EntitySpawnReason.COMMAND);
        g.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(0.42);
        g.refreshDimensions();
        g.snapTo(gras.getX() + 0.5, gras.getY(), gras.getZ() + 0.5, 0, 0);
        sl.addFreshEntity(g);
        ServerPlayer p = GuhMockPlayer.of(helper);
        p.snapTo(gras.getX() + 0.5, gras.getY(), gras.getZ() - 1.5, 0, 0);
        var ogen = net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES;
        Vec3 doel = Vec3.atCenterOf(gras).add(0, -0.35, 0);
        p.lookAt(ogen, doel);
        helper.assertTrue(NpcKlik.achter(p, gras) == g, "the baby guh in the grass is clicked");
        for (int y = 0; y <= 2; y++) {
            sl.setBlock(gras.north().above(y), Blocks.STONE.defaultBlockState(), 2);
        }
        helper.assertTrue(NpcKlik.achter(p, gras) == null, "not through a wall");
        for (int y = 0; y <= 2; y++) {
            sl.setBlock(gras.north().above(y), Blocks.AIR.defaultBlockState(), 2);
        }
        p.lookAt(ogen, doel.add(3, 0, 0));
        helper.assertTrue(NpcKlik.achter(p, gras) == null, "not when looking past it");
        p.lookAt(ogen, doel);
        sl.setBlock(gras, Blocks.TORCH.defaultBlockState(), 2);
        helper.assertTrue(NpcKlik.achter(p, gras) == null, "not a plant: that block stays the click");
        g.discard();
        helper.succeed();
    }
}
