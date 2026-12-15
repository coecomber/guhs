package nl.juiced.guhs.feature.guhscape.riool;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * SavedData {@code guhs:gs_riool} (with the guhscape level): which version of the riool is built, every guh's Rattenkoning kill count
 * and who earned the title "Rattenvorst" (the crown drop; there is no title system yet, see the report).
 */
public final class RioolData extends SavedData {
    public static final SavedDataType<RioolData> TYPE = GuhSavedData.tagType("gs_riool", RioolData::new, RioolData::load, RioolData::save);

    public int gebouwd;
    public final Map<UUID, Integer> kc = new HashMap<>();
    public final Map<UUID, Boolean> rattenvorst = new HashMap<>();

    public static RioolData van(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** One more kill for this guh; the new count. */
    public int telKill(UUID speler) {
        int n = kc.merge(speler, 1, Integer::sum);
        setDirty();
        return n;
    }

    private CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("gebouwd", gebouwd);
        CompoundTag k = new CompoundTag();
        kc.forEach((u, n) -> k.putInt(u.toString(), n));
        t.put("kc", k);
        CompoundTag v = new CompoundTag();
        rattenvorst.forEach((u, b) -> v.putBoolean(u.toString(), b));
        t.put("rattenvorst", v);
        return t;
    }

    private static RioolData load(CompoundTag t) {
        RioolData d = new RioolData();
        d.gebouwd = t.getIntOr("gebouwd", 0);
        CompoundTag k = t.getCompoundOrEmpty("kc");
        for (String s : k.keySet()) {
            try {
                d.kc.put(UUID.fromString(s), k.getIntOr(s, 0));
            } catch (IllegalArgumentException e) {
                // (not a uuid)
            }
        }
        CompoundTag v = t.getCompoundOrEmpty("rattenvorst");
        for (String s : v.keySet()) {
            try {
                d.rattenvorst.put(UUID.fromString(s), v.getBooleanOr(s, false));
            } catch (IllegalArgumentException e) {
                // (not a uuid)
            }
        }
        return d;
    }
}
