package nl.juiced.guhs.feature.vadsrijk.contra.schip;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * VW-SCHIP: the Vadsschip's timetable, server-wide ({@code data/guhs_vw_schip.dat}): how often it sails (seconds between two
 * horns) and the world tick of a horn (the phase). {@code /guhs vadsrijk contraptie vadsschip vertrek|interval}.
 */
public final class SchipData extends SavedData {
    /** Default: every 10 minutes. */
    public static final int STANDAARD = 600;
    static final SavedDataType<SchipData> TYPE = GuhSavedData.tagType("vw_schip", SchipData::new, SchipData::load, SchipData::save);

    public int periode = STANDAARD;
    public long start;

    public static SchipData get(MinecraftServer server) {
        return GuhSavedData.get(server.overworld(), TYPE, "guhs_vw_schip");
    }

    private static SchipData load(CompoundTag t) {
        SchipData d = new SchipData();
        d.periode = Math.max(60, t.getIntOr("periode", STANDAARD));
        d.start = t.getLongOr("start", 0L);
        return d;
    }

    private CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("periode", periode);
        t.putLong("start", start);
        return t;
    }
}
