package nl.juiced.guhs.feature.vadsrijk.contra;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import nl.juiced.guhs.feature.vadsrijk.kern.Vadsrijk;
import nl.juiced.guhs.feature.vadsrijk.zone7.wereld.Z7WereldPlekken;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * VW-CONTRA: where the machines stand in Vadswatt (zone 7). The spots are the world slice's {@code anker_*} points
 * ({@link Z7WereldPlekken#ALLE}, read live, no copy); the kind and facing per spot are here (guhs_vw_tools/ZONE7_PLEKKEN.md). The
 * zone's tiles build the surroundings (niches, basins, aqueduct, tank, plazas); the anchors are set here when a chunk with a spot
 * loads in Het Vadsrijk, only while zone 7 is open ({@link ZonePoort#open()} &gt;= 7: never on live while the zone is closed).
 * An anchor removed with {@code /guhs vadsrijk contraptie weg} is remembered ({@link Weg}, saved) and not set again;
 * {@code /guhs vadsrijk contraptie vadswatt} sets them all at once (any gate) and forgets those removals.
 */
public final class VadswattAnkers {
    public record Anker(String id, ContraSoort soort, BlockPos pos, Direction facing) {
    }

    private record Soort(String id, ContraSoort soort, Direction facing, int dy, String plek) {
        Soort(String id, ContraSoort soort, Direction facing) {
            this(id, soort, facing, 0, id);
        }
    }

    private static final List<Soort> SOORTEN = List.of(
            new Soort("raderkade_1", ContraSoort.RADERKADE, Direction.SOUTH),
            new Soort("raderkade_2", ContraSoort.RADERKADE, Direction.SOUTH),
            new Soort("raderkade_3", ContraSoort.RADERKADE, Direction.SOUTH),
            new Soort("raderkade_4", ContraSoort.RADERKADE, Direction.SOUTH),
            new Soort("poortwachter", ContraSoort.POORTWACHTER, Direction.SOUTH),
            new Soort("stoomgeisers", ContraSoort.STOOMGEISERS, Direction.SOUTH),
            new Soort("hemelorrery", ContraSoort.HEMELORRERY, Direction.SOUTH),
            new Soort("raderlift", ContraSoort.RADERLIFT, Direction.SOUTH),
            new Soort("bubbelbatterijen", ContraSoort.BUBBELBATTERIJEN, Direction.NORTH),
            new Soort("vadsschroef", ContraSoort.VADSSCHROEF, Direction.WEST),
            new Soort("stoomcarrousel", ContraSoort.STOOMCARROUSEL, Direction.SOUTH),
            new Soort("zonnekroon", ContraSoort.ZONNEKROON, Direction.SOUTH),
            new Soort("stormvanger", ContraSoort.STORMVANGER, Direction.SOUTH),
            new Soort("windvlieger_1", ContraSoort.WINDVLIEGER, Direction.SOUTH),
            new Soort("windvlieger_2", ContraSoort.WINDVLIEGER, Direction.SOUTH),
            new Soort("windvlieger_3", ContraSoort.WINDVLIEGER, Direction.SOUTH),
            new Soort("guhrad", ContraSoort.GUHRAD, Direction.SOUTH),
            new Soort("vadsschip", ContraSoort.VADSSCHIP, Direction.NORTH),
            // Z7-STAD: the hourly automatenparade in the Klokspits, and the tram cabins on the ring (anchor inside the Radertoren, 3
            // below the perron's stand spot, out of the way)
            new Soort("klokspits", ContraSoort.KLOKSPITS, Direction.SOUTH, 0, "klokspits_parade"),
            new Soort("tramring", ContraSoort.TRAMRING, Direction.SOUTH, -3, "tram_perron"));

    /** Every machine with its spot (spots the world slice does not have are left out). */
    public static final List<Anker> ALLE = alle();

    private static List<Anker> alle() {
        List<Anker> l = new ArrayList<>();
        for (Soort s : SOORTEN) {
            BlockPos p = s.soort() == ContraSoort.VADSSCHIP ? nl.juiced.guhs.feature.vadsrijk.contra.schip.Schepen.ligplaats()
                    : Z7WereldPlekken.plek("anker_" + s.plek());
            if (p != null) {
                p = p.above(s.dy());
                l.add(new Anker(s.id(), s.soort(), p, s.facing()));
            }
        }
        return List.copyOf(l);
    }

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
                if (sl != null && sl.isLoaded(a.pos()) && !Weg.get(e.getServer()).ids.contains(a.id())) {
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

    /** All machines now (loads their chunks) and forgets earlier removals. Returns how many were newly placed. */
    public static int zetAlle(ServerLevel sl) {
        Weg w = Weg.get(sl.getServer());
        w.ids.clear();
        w.setDirty();
        int n = 0;
        for (Anker a : ALLE) {
            if (zet(sl, a)) {
                n++;
            }
        }
        return n;
    }

    /** The Vadswatt spot at this position in this level, or null. */
    @Nullable
    static Anker op(ServerLevel sl, BlockPos pos) {
        if (!Vadsrijk.in(sl)) {
            return null;
        }
        for (Anker a : ALLE) {
            if (a.pos().equals(pos)) {
                return a;
            }
        }
        return null;
    }

    /** An admin removed this Vadswatt machine: don't set it again by itself. */
    static void weggehaald(ServerLevel sl, BlockPos pos) {
        Anker a = op(sl, pos);
        if (a != null) {
            Weg w = Weg.get(sl.getServer());
            w.ids.add(a.id());
            w.setDirty();
        }
    }

    /** The Vadswatt machines an admin removed ({@code data/guhs_vw_contra_weg.dat}). */
    static final class Weg extends SavedData {
        static final SavedDataType<Weg> TYPE = GuhSavedData.tagType("vw_contra_weg", Weg::new, Weg::load, Weg::save);
        final Set<String> ids = new HashSet<>();

        static Weg get(MinecraftServer server) {
            return GuhSavedData.get(server.overworld(), TYPE, "guhs_vw_contra_weg");
        }

        private static Weg load(CompoundTag t) {
            Weg w = new Weg();
            for (Tag x : t.getListOrEmpty("weg")) {
                x.asString().ifPresent(w.ids::add);
            }
            return w;
        }

        private CompoundTag save() {
            CompoundTag t = new CompoundTag();
            ListTag l = new ListTag();
            ids.stream().sorted().forEach(s -> l.add(StringTag.valueOf(s)));
            t.put("weg", l);
            return t;
        }
    }
}
