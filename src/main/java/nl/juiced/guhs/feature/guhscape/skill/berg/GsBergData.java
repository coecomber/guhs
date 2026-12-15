package nl.juiced.guhs.feature.guhscape.skill.berg;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * Shared state of skills-berg (SavedData {@code guhs:gs_berg}, with the guhscape level): which version of our places is built, and
 * every emptied rock with the game time it is full again (MECHANIEK.md 4.5: the time also runs while its chunk is unloaded; the
 * rock is filled as soon as it is loaded and its time has passed).
 */
public final class GsBergData extends SavedData {
    public static final SavedDataType<GsBergData> TYPE = GuhSavedData.tagType("gs_berg", GsBergData::new, GsBergData::load, GsBergData::save);

    /** The version of the Knabbelstede places / the test corner that is built (0 = nothing yet). */
    public int knabbelstede, test;
    /** Emptied rocks: block pos (long) -> game time it is full again. */
    public final Map<Long, Long> leeg = new HashMap<>();

    public static GsBergData van(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    private CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("knabbelstede", knabbelstede);
        t.putInt("test", test);
        ListTag l = new ListTag();
        for (var e : leeg.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", e.getKey());
            c.putLong("terug", e.getValue());
            l.add(c);
        }
        t.put("leeg", l);
        return t;
    }

    private static GsBergData load(CompoundTag t) {
        GsBergData d = new GsBergData();
        d.knabbelstede = t.getIntOr("knabbelstede", 0);
        d.test = t.getIntOr("test", 0);
        for (Tag x : t.getListOrEmpty("leeg")) {
            if (x instanceof CompoundTag c) {
                d.leeg.put(c.getLongOr("pos", 0L), c.getLongOr("terug", 0L));
            }
        }
        return d;
    }
}
