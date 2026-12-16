package nl.juiced.guhs.feature.guhscape.baas3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/** SavedData {@code guhs:gs_baas3} (with the guhscape level): which arena version is built per boss, and every guh's kill count per boss. */
public final class Baas3Data extends SavedData {
    public static final SavedDataType<Baas3Data> TYPE = GuhSavedData.tagType("gs_baas3", Baas3Data::new, Baas3Data::load, Baas3Data::save);

    public final Map<String, Integer> gebouwd = new HashMap<>();
    /** boss id -> player -> kills. */
    public final Map<String, Map<UUID, Integer>> kc = new HashMap<>();

    public static Baas3Data van(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public int telKill(String baas, UUID speler) {
        int n = kc.computeIfAbsent(baas, k -> new HashMap<>()).merge(speler, 1, Integer::sum);
        setDirty();
        return n;
    }

    private CompoundTag save() {
        CompoundTag t = new CompoundTag();
        CompoundTag g = new CompoundTag();
        gebouwd.forEach(g::putInt);
        t.put("gebouwd", g);
        CompoundTag k = new CompoundTag();
        kc.forEach((baas, m) -> {
            CompoundTag b = new CompoundTag();
            m.forEach((u, n) -> b.putInt(u.toString(), n));
            k.put(baas, b);
        });
        t.put("kc", k);
        return t;
    }

    private static Baas3Data load(CompoundTag t) {
        Baas3Data d = new Baas3Data();
        CompoundTag g = t.getCompoundOrEmpty("gebouwd");
        for (String s : g.keySet()) {
            d.gebouwd.put(s, g.getIntOr(s, 0));
        }
        CompoundTag k = t.getCompoundOrEmpty("kc");
        for (String baas : k.keySet()) {
            CompoundTag b = k.getCompoundOrEmpty(baas);
            Map<UUID, Integer> m = new HashMap<>();
            for (String s : b.keySet()) {
                try {
                    m.put(UUID.fromString(s), b.getIntOr(s, 0));
                } catch (IllegalArgumentException e) {
                    // (not a uuid)
                }
            }
            d.kc.put(baas, m);
        }
        return d;
    }
}
