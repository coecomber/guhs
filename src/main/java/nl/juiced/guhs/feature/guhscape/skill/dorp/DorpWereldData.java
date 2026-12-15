package nl.juiced.guhs.feature.guhscape.skill.dorp;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * The shared skills-dorp state of the Guhscape world (SavedData {@code guhs:gs_dorp}): which version of each place is built, and
 * until when a stall / chest / nettle / frogspawn is empty for everybody (world game time, so it survives a restart).
 */
public final class DorpWereldData extends SavedData {
    public static final SavedDataType<DorpWereldData> TYPE = GuhSavedData.tagType("gs_dorp", DorpWereldData::new, DorpWereldData::load,
            DorpWereldData::save);

    /** Built version per place (DorpPlekken.Plaats name). */
    final Map<String, Integer> gebouwd = new HashMap<>();
    /** Key (plek id or a block "x,y,z") -> the game time it is back. */
    final Map<String, Long> terug = new HashMap<>();

    public static DorpWereldData van(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** Game ticks (0.6 s) -> world ticks. */
    static long wereld(int gsTicks) {
        return gsTicks * 12L;
    }

    public boolean leeg(ServerLevel level, String sleutel) {
        Long t = terug.get(sleutel);
        return t != null && level.getGameTime() < t;
    }

    public void maakLeeg(ServerLevel level, String sleutel, int gsTicks) {
        terug.put(sleutel, level.getGameTime() + wereld(gsTicks));
        setDirty();
    }

    /** Was empty and its time has come (removed: call once and refill). */
    boolean terugNu(ServerLevel level, String sleutel) {
        Long t = terug.get(sleutel);
        if (t != null && level.getGameTime() >= t) {
            terug.remove(sleutel);
            setDirty();
            return true;
        }
        return false;
    }

    int versie(DorpPlekken.Plaats p) {
        return gebouwd.getOrDefault(p.name(), 0);
    }

    void zetVersie(DorpPlekken.Plaats p, int v) {
        gebouwd.put(p.name(), v);
        setDirty();
    }

    private CompoundTag save() {
        CompoundTag t = new CompoundTag();
        CompoundTag g = new CompoundTag();
        gebouwd.forEach(g::putInt);
        t.put("gebouwd", g);
        CompoundTag l = new CompoundTag();
        terug.forEach(l::putLong);
        t.put("terug", l);
        return t;
    }

    private static DorpWereldData load(CompoundTag t) {
        DorpWereldData d = new DorpWereldData();
        CompoundTag g = t.getCompoundOrEmpty("gebouwd");
        for (String k : g.keySet()) {
            d.gebouwd.put(k, g.getIntOr(k, 0));
        }
        CompoundTag l = t.getCompoundOrEmpty("terug");
        for (String k : l.keySet()) {
            d.terug.put(k, l.getLongOr(k, 0L));
        }
        return d;
    }
}
