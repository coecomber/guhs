package nl.juiced.guhs.feature.vadsrijk.zone7.raid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * Z7-RAID: what the raid remembers server-wide ({@code data/guhs/vadsrijk_z7raid.dat}): which version of the template is placed
 * and how many clears there were. The running raid (group, floor, queue) is NOT saved: a restart frees the tower (like zone 6).
 */
public final class Z7RaidData extends SavedData {
    static final SavedDataType<Z7RaidData> TYPE = GuhSavedData.tagType("vadsrijk_z7raid", Z7RaidData::new, Z7RaidData::load, Z7RaidData::save);

    public int bouwVersie;
    public int clears;

    public static Z7RaidData get(MinecraftServer server) {
        return GuhSavedData.get(server.overworld(), TYPE, "guhs_vadsrijk_z7raid");
    }

    public void zet(Runnable r) {
        r.run();
        setDirty();
    }

    private static Z7RaidData load(CompoundTag t) {
        Z7RaidData d = new Z7RaidData();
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
