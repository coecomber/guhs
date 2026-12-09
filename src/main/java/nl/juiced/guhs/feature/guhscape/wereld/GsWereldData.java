package nl.juiced.guhs.feature.guhscape.wereld;

import java.util.ArrayList;
import java.util.List;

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
 * The shared state of the Guhscape world (SavedData {@code guhs:gs_wereld}, kept with the guhscape level): which version of the
 * test area is built, the trees (and when a felled one comes back), the chicken pens. Shared by every player, as in the old
 * game: a felled tree is a stump for everybody until it grows back.
 */
public final class GsWereldData extends SavedData {
    public static final SavedDataType<GsWereldData> TYPE = GuhSavedData.tagType("gs_wereld", GsWereldData::new, GsWereldData::load, GsWereldData::save);

    /** The version of the test area that is built (0 = nothing yet). */
    public int gebouwd;
    public final List<GsBoom> bomen = new ArrayList<>();
    public final List<Hok> hokken = new ArrayList<>();

    /** A chicken pen: its middle, the half size of the inside (tiles) and how many chickens live in it. */
    public static final class Hok {
        public final BlockPos midden;
        public final int straal, aantal;
        /** The game time from which a missing chicken may come back (0 = whenever). */
        public long terugVanaf;

        public Hok(BlockPos midden, int straal, int aantal) {
            this.midden = midden;
            this.straal = straal;
            this.aantal = aantal;
        }
    }

    public static GsWereldData van(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    @Nullable
    public GsBoom boomBij(BlockPos pos) {
        for (GsBoom b : bomen) {
            if (b.bevat(pos)) {
                return b;
            }
        }
        return null;
    }

    public void vuil() {
        setDirty();
    }

    private CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("gebouwd", gebouwd);
        ListTag bl = new ListTag();
        for (GsBoom b : bomen) {
            CompoundTag c = new CompoundTag();
            c.putLong("stam", b.stam.asLong());
            c.putString("soort", b.soort.name());
            c.putLong("terug", b.terugOp);
            bl.add(c);
        }
        t.put("bomen", bl);
        ListTag hl = new ListTag();
        for (Hok h : hokken) {
            CompoundTag c = new CompoundTag();
            c.putLong("midden", h.midden.asLong());
            c.putInt("straal", h.straal);
            c.putInt("aantal", h.aantal);
            hl.add(c);
        }
        t.put("hokken", hl);
        return t;
    }

    private static GsWereldData load(CompoundTag t) {
        GsWereldData d = new GsWereldData();
        d.gebouwd = t.getIntOr("gebouwd", 0);
        for (Tag x : t.getListOrEmpty("bomen")) {
            if (x instanceof CompoundTag c) {
                GsBoom.Soort soort;
                try {
                    soort = GsBoom.Soort.valueOf(c.getStringOr("soort", "BOOM"));
                } catch (IllegalArgumentException e) {
                    soort = GsBoom.Soort.BOOM;
                }
                GsBoom b = new GsBoom(BlockPos.of(c.getLongOr("stam", 0L)), soort);
                b.terugOp = c.getLongOr("terug", 0L);
                d.bomen.add(b);
            }
        }
        for (Tag x : t.getListOrEmpty("hokken")) {
            if (x instanceof CompoundTag c) {
                d.hokken.add(new Hok(BlockPos.of(c.getLongOr("midden", 0L)), c.getIntOr("straal", 3), c.getIntOr("aantal", 4)));
            }
        }
        return d;
    }
}
