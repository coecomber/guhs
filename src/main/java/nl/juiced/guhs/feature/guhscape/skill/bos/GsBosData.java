package nl.juiced.guhs.feature.guhscape.skill.bos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * Saved state of skills-bos in the Guhscape world (SavedData {@code guhs:gs_bos}): the burning fires (they go out and leave ashes,
 * also after a restart) and the laid traps (owner, when laid, what is caught). Times are in level game time (server ticks), because
 * the Guhscape game tick counter starts at 0 after every restart. Fishing spots are not saved: they are put back on demand.
 */
public final class GsBosData extends SavedData {
    public static final SavedDataType<GsBosData> TYPE = GuhSavedData.tagType("gs_bos", GsBosData::new, GsBosData::load, GsBosData::save);

    /** A fire made with Vuurmaken: where, and the level time it goes out. */
    public static final class Vuur {
        public final BlockPos pos;
        public final long uitOp;

        public Vuur(BlockPos pos, long uitOp) {
            this.pos = pos.immutable();
            this.uitOp = uitOp;
        }
    }

    /** A laid trap: where, whose, which kind, the level time it was laid, and what it caught (null = nothing yet). */
    public static final class Val {
        public final BlockPos pos;
        public final UUID eigenaar;
        public final GsJagen.ValSoort soort;
        public final long gezetOp;
        @Nullable
        public GsJagen.Beest vangst;

        public Val(BlockPos pos, UUID eigenaar, GsJagen.ValSoort soort, long gezetOp) {
            this.pos = pos.immutable();
            this.eigenaar = eigenaar;
            this.soort = soort;
            this.gezetOp = gezetOp;
        }
    }

    public final List<Vuur> vuren = new ArrayList<>();
    public final List<Val> vallen = new ArrayList<>();

    public static GsBosData van(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    @Nullable
    public Vuur vuurOp(BlockPos p) {
        for (Vuur v : vuren) {
            if (v.pos.equals(p)) {
                return v;
            }
        }
        return null;
    }

    @Nullable
    public Val valOp(BlockPos p) {
        for (Val v : vallen) {
            if (v.pos.equals(p)) {
                return v;
            }
        }
        return null;
    }

    public int vallenVan(UUID speler) {
        int n = 0;
        for (Val v : vallen) {
            if (v.eigenaar.equals(speler)) {
                n++;
            }
        }
        return n;
    }

    private CompoundTag save() {
        CompoundTag t = new CompoundTag();
        ListTag vl = new ListTag();
        for (Vuur v : vuren) {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", v.pos.asLong());
            c.putLong("uit", v.uitOp);
            vl.add(c);
        }
        t.put("vuren", vl);
        ListTag al = new ListTag();
        for (Val v : vallen) {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", v.pos.asLong());
            c.putString("eigenaar", v.eigenaar.toString());
            c.putString("soort", v.soort.name());
            c.putLong("gezet", v.gezetOp);
            if (v.vangst != null) {
                c.putString("vangst", v.vangst.name());
            }
            al.add(c);
        }
        t.put("vallen", al);
        return t;
    }

    private static GsBosData load(CompoundTag t) {
        GsBosData d = new GsBosData();
        for (Tag x : t.getListOrEmpty("vuren")) {
            if (x instanceof CompoundTag c) {
                d.vuren.add(new Vuur(BlockPos.of(c.getLongOr("pos", 0L)), c.getLongOr("uit", 0L)));
            }
        }
        for (Tag x : t.getListOrEmpty("vallen")) {
            if (x instanceof CompoundTag c) {
                try {
                    Val v = new Val(BlockPos.of(c.getLongOr("pos", 0L)), UUID.fromString(c.getStringOr("eigenaar", "")),
                            GsJagen.ValSoort.valueOf(c.getStringOr("soort", "STRIK")), c.getLongOr("gezet", 0L));
                    String vangst = c.getStringOr("vangst", "");
                    v.vangst = vangst.isEmpty() ? null : GsJagen.Beest.valueOf(vangst);
                    d.vallen.add(v);
                } catch (IllegalArgumentException e) {
                    // (an old or broken entry: dropped)
                }
            }
        }
        return d;
    }
}
