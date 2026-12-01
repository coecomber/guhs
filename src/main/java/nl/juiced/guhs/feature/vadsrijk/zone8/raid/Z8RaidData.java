package nl.juiced.guhs.feature.vadsrijk.zone8.raid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * Z8-RAID: what the raid remembers server-wide ({@code data/guhs/vadsrijk_z8raid.dat}): which version of the castle is placed and how
 * many clears there were. The running raid (group, stop, queue) is NOT saved: a restart frees the castle (like zones 6 and 7).
 */
public final class Z8RaidData extends SavedData {
    static final SavedDataType<Z8RaidData> TYPE = GuhSavedData.tagType("vadsrijk_z8raid", Z8RaidData::new, Z8RaidData::load, Z8RaidData::save);

    public int bouwVersie;
    public int clears;

    public static Z8RaidData get(MinecraftServer server) {
        return GuhSavedData.get(server.overworld(), TYPE, "guhs_vadsrijk_z8raid");
    }

    public void zet(Runnable r) {
        r.run();
        setDirty();
    }

    private static Z8RaidData load(CompoundTag t) {
        Z8RaidData d = new Z8RaidData();
        d.bouwVersie = t.getIntOr("bouw", 0);
        d.clears = t.getIntOr("clears", 0);
        return d;
    }

    private CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("bouw", bouwVersie);
        t.putInt("clears", clears);
        return t;
    }
}
