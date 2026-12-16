package nl.juiced.guhs.feature.guhscape.wereld.lader;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import nl.juiced.guhs.feature.guhscape.baas.BaasArena;
import nl.juiced.guhs.feature.guhscape.baas.Bazen;
import nl.juiced.guhs.feature.guhscape.baas.WereldVak;
import nl.juiced.guhs.feature.guhscape.baas2.Baas2;
import nl.juiced.guhs.feature.guhscape.baas2.Baas2Arena;
import nl.juiced.guhs.feature.guhscape.baas3.Baas3Arena;
import nl.juiced.guhs.feature.guhscape.baas3.Bazen3;
import nl.juiced.guhs.feature.guhscape.kern.GsBeweging;
import nl.juiced.guhs.feature.guhscape.kern.GsTick;
import nl.juiced.guhs.gametest.GuhMockPlayer;
import nl.juiced.guhs.gametest.GuhTest;

/**
 * Game tests of the golf 4 merge (batch gs_samenvoeg; {@code -Pgt=GsSamenvoegGameTests}):
 * <ul>
 *   <li>{@link #bazenEnMonstersGekoppeld}: every {@code baas} of plekken.csv has a world arena of one of the three boss packages,
 *   with the csv rectangle, and the lader leaves it to them; every {@code monster} id of the csv can be made.</li>
 *   <li>{@link #wereldBaasInZijnVak}: a world arena (a room of the test's own, not the package) of each package: the boss is put
 *   on its place asleep once a guh is near, the room's floor is measured (a pillar is no floor), and it wakes when the guh walks in.</li>
 * </ul>
 */
public class GsSamenvoegGameTests {
    private static final String BATCH = "gs_samenvoeg";

    private static void log(GameTestHelper h, String s) {
        h.getLevel().getServer().sendSystemMessage(Component.literal("[gs_samenvoeg] " + s));
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void bazenEnMonstersGekoppeld(GameTestHelper h) {
        List<GsPlek> bazen = GsPlekken.van("baas");
        h.assertTrue(bazen.size() >= 11, "the csv has the 11 bosses: " + bazen.size());
        Map<String, String> waar = new TreeMap<>();
        for (Bazen b : Bazen.wereld()) {
            waar.put(b.arena.wereld().plekId, "baas:" + b.soort.id() + " " + b.arena.wereld());
        }
        for (Baas2Arena a : Baas2.wereld()) {
            waar.put(a.wereld.plekId, "baas2:" + a.id + " " + a.wereld);
        }
        for (Bazen3 b : Bazen3.wereld()) {
            waar.put(b.arena.wereld().plekId, "baas3:" + b.soort.id() + " " + b.arena.wereld());
        }
        for (GsPlek pl : bazen) {
            String w = waar.get(pl.id());
            log(h, pl.id() + " -> " + w);
            h.assertTrue(w != null, "boss " + pl.id() + " has a world arena");
            h.assertTrue(GsPlekkenWereld.ZELF.contains(pl.id()), "the lader leaves " + pl.id() + " to its package");
            h.assertTrue(GsPlekkenWereld.registerId(pl.id(), true) != null, pl.id() + " is in GsSpawnRegister");
            int[] r = pl.arena();
            h.assertTrue(r != null && w.contains(r[0] + ";" + r[1] + ";" + r[2] + ";" + r[3]), pl.id() + " fights in the csv rectangle: " + w);
        }
        List<String> mist = new ArrayList<>();
        int n = 0;
        for (GsPlek pl : GsPlekken.van("monster")) {
            n++;
            if (GsPlekkenWereld.registerId(pl.id(), false) == null && GsPlekkenWereld.oudeSoort(pl.id()) == null && !mist.contains(pl.id())) {
                mist.add(pl.id());
            }
        }
        log(h, n + " monster plekken; without code: " + mist);
        h.assertTrue(mist.isEmpty(), "every monster of the csv can be made: missing " + mist);
        h.succeed();
    }

    /** A flat 13 x 13 stone room around (0, 1, 0) of the test with a pillar; the csv place in its middle. */
    private static GsPlek kamer(GameTestHelper h, String id) {
        BlockPos o = h.absolutePos(new BlockPos(8, 1, 8));
        ServerLevel level = h.getLevel();
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                level.setBlockAndUpdate(o.offset(x, 0, z), Blocks.STONE.defaultBlockState());
                for (int y = 1; y <= 4; y++) {
                    level.setBlockAndUpdate(o.offset(x, y, z), Blocks.AIR.defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(o.offset(4, 1, 4), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(o.offset(4, 2, 4), Blocks.STONE.defaultBlockState());
        return new GsPlek("baas", id, o.getX(), o.getY(), o.getZ(), (o.getX() - 6) + ";" + (o.getZ() - 6) + ";" + (o.getX() + 6) + ";" + (o.getZ() + 6));
    }

    private static void zet(ServerPlayer p, BlockPos t) {
        GsTick.stop(p);
        var pos = GsBeweging.stand(p.level(), t);
        p.teleportTo(pos.x, pos.y, pos.z);
        GsBeweging.zet(p, t);
    }

    @GuhTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void wereldBaasInZijnVak(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = GuhMockPlayer.of(h);
        List<ServerPlayer> ps = List.of(p);
        long t = 1000;
        try {
            // bazenA: Spierbal (3x3)
            GsPlek pl = kamer(h, "spierbal");
            WereldVak v = new WereldVak(pl, false);
            Bazen z = new Bazen(Bazen.SOORTEN.get("spierbal"), BaasArena.wereld("spierbal", v), true);
            BlockPos buiten = pl.voet().offset(0, 0, 9);
            zet(p, buiten);
            z.tick(level, v.dichtbij(GsTick.loper(p).tile) ? ps : List.of(), t++);
            h.assertTrue(z.baas != null && !z.baas.wakker, "Spierbal is there, asleep, when a guh comes near");
            h.assertTrue(z.baas.tile.equals(pl.voet()), "on his csv place: " + z.baas.tile);
            h.assertTrue(v.vloerTegels().size() == 13 * 13 - 1, "the room's floor without the pillar: " + v.vloerTegels().size());
            h.assertTrue(!z.arena.vloer(pl.voet().offset(4, 0, 4)) && z.arena.vloer(pl.voet().offset(-6, 0, -6)), "pillar no floor, corner floor");
            zet(p, pl.voet().offset(0, 0, 3));
            for (int i = 0; i < 3; i++) {
                z.tick(level, ps, t++);
            }
            h.assertTrue(z.baas.wakker, "he wakes when the guh walks into the rectangle");
            z.baas.discard();

            // bazenB: Ouwe Molshoop
            GsPlek pl2 = kamer(h, Baas2.MOL);
            Baas2Arena a = new Baas2Arena(Baas2.MOL, new WereldVak(pl2, false), true);
            zet(p, pl2.voet().offset(0, 0, 9));
            Baas2.tick(level, a, ps, t++);
            h.assertTrue(a.baas != null && a.baas.tile.equals(pl2.voet()), "Ouwe Molshoop on his csv place: " + (a.baas == null ? null : a.baas.tile));
            h.assertTrue(a.vloer(pl2.voet().offset(-6, 0, 6)) && !a.vloer(pl2.voet().offset(4, 0, 4)) && a.binnen(pl2.voet().offset(6, 0, 6))
                    && !a.binnen(pl2.voet().offset(7, 0, 0)), "his fight is the rectangle");
            a.baas.discard();

            // bazenC: Prutsel (2x2)
            GsPlek pl3 = kamer(h, "demon/prutsel");
            Bazen3 c = new Bazen3(Bazen3.SOORTEN.get("prutsel"), Baas3Arena.wereld("prutsel", new WereldVak(pl3, false)), true);
            zet(p, pl3.voet().offset(0, 0, 9));
            c.tick(level, ps, t++);
            h.assertTrue(c.baas != null && !c.baas.wakker && c.baas.tile.equals(pl3.voet()), "Prutsel asleep on his csv place");
            zet(p, pl3.voet().offset(0, 0, 3));
            for (int i = 0; i < 3; i++) {
                c.tick(level, ps, t++);
            }
            h.assertTrue(c.baas.wakker, "Prutsel wakes when the guh walks in");
            c.baas.discard();
        } finally {
            nl.juiced.guhs.feature.guhscape.gevecht.GsTreffers.landen(level, t + 100);   // (no hit of these bosses stays planned for other tests)
            GsTick.vergeet(p.getUUID());
            p.discard();
        }
        h.succeed();
    }
}
