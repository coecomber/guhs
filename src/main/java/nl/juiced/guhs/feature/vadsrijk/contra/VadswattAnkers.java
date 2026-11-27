package nl.juiced.guhs.feature.vadsrijk.contra;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * VW-CONTRA: where the machines stand in Vadswatt (zone 7), from the world slice's guhs_vw_tools/ZONE7_PLEKKEN.md (the
 * {@code anker_*} spots of the built tiles; their facings, "up" = south). The zone's tiles only reserve the space and build the
 * surroundings (niches, plinths, plazas, winch houses); the anchors are set here, when a chunk with a spot loads in Het
 * Vadsrijk, and only while zone 7 is open ({@link ZonePoort#open()} &gt;= 7: never on live while the zone is closed).
 * {@code /guhs vadsrijk contraptie vadswatt} sets them all at once (any gate).
 */
public final class VadswattAnkers {
    public record Anker(String id, ContraSoort soort, BlockPos pos, Direction facing) {
    }

    public static final List<Anker> ALLE = List.of(
            new Anker("raderkade_1", ContraSoort.RADERKADE, new BlockPos(3912, 63, -1229), Direction.SOUTH),
            new Anker("raderkade_2", ContraSoort.RADERKADE, new BlockPos(3939, 63, -1229), Direction.SOUTH),
            new Anker("raderkade_3", ContraSoort.RADERKADE, new BlockPos(3966, 63, -1229), Direction.SOUTH),
            new Anker("raderkade_4", ContraSoort.RADERKADE, new BlockPos(3993, 63, -1229), Direction.SOUTH),
            new Anker("poortwachter", ContraSoort.POORTWACHTER, new BlockPos(3814, 60, -1222), Direction.SOUTH),
            new Anker("stoomgeisers", ContraSoort.STOOMGEISERS, new BlockPos(3810, 64, -1398), Direction.SOUTH),
            new Anker("hemelorrery", ContraSoort.HEMELORRERY, new BlockPos(3960, 87, -1619), Direction.SOUTH),
            new Anker("raderlift", ContraSoort.RADERLIFT, new BlockPos(3743, 62, -1222), Direction.EAST),
            new Anker("bubbelbatterijen", ContraSoort.BUBBELBATTERIJEN, new BlockPos(3886, 65, -1512), Direction.SOUTH),
            new Anker("vadsschroef", ContraSoort.VADSSCHROEF, new BlockPos(3596, 62, -1322), Direction.EAST),
            new Anker("stoomcarrousel", ContraSoort.STOOMCARROUSEL, new BlockPos(3878, 65, -1380), Direction.SOUTH),
            new Anker("zonnekroon", ContraSoort.ZONNEKROON, new BlockPos(4385, 77, -1942), Direction.SOUTH),
            new Anker("stormvanger", ContraSoort.STORMVANGER, new BlockPos(4015, 98, -1892), Direction.SOUTH),
            new Anker("windvlieger_1", ContraSoort.WINDVLIEGER, new BlockPos(4225, 78, -1711), Direction.NORTH),
            new Anker("windvlieger_2", ContraSoort.WINDVLIEGER, new BlockPos(4277, 81, -1683), Direction.NORTH),
            new Anker("windvlieger_3", ContraSoort.WINDVLIEGER, new BlockPos(4329, 92, -1655), Direction.NORTH),
            new Anker("guhrad", ContraSoort.GUHRAD, new BlockPos(3840, 96, -1442), Direction.SOUTH));

    private static final ConcurrentLinkedQueue<Anker> WACHT = new ConcurrentLinkedQueue<>();

    private VadswattAnkers() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (!(e.getLevel() instanceof ServerLevel sl) || !Vadsrijk.in(sl) || ZonePoort.open() < 7) {
                return;
            }
            ChunkPos cp = e.getChunk().getPos();
            for (Anker a : ALLE) {
                if (ChunkPos.containing(a.pos()).equals(cp) && !WACHT.contains(a)) {
                    WACHT.add(a);
                }
            }
        });
        nl.juiced.guhs.world.TikWacht.post("Contrapties:vadswatt", e -> {
            Anker a = WACHT.poll();
            if (a != null) {
                ServerLevel sl = Vadsrijk.level(e.getServer());
                if (sl != null && sl.isLoaded(a.pos())) {
                    zet(sl, a);
                }
            }
        });
    }

    /** Sets one machine when its spot does not hold an anchor yet. True = newly placed. */
    public static boolean zet(ServerLevel sl, Anker a) {
        if (sl.getBlockState(a.pos()).is(Contrapties.BLOK.get())) {
            return false;
        }
        return Contrapties.plaats(sl, a.pos(), a.soort(), a.facing()) != null;
    }

    /** All machines now (loads their chunks). Returns how many were newly placed. */
    public static int zetAlle(ServerLevel sl) {
        int n = 0;
        for (Anker a : ALLE) {
            if (zet(sl, a)) {
                n++;
            }
        }
        return n;
    }
}
