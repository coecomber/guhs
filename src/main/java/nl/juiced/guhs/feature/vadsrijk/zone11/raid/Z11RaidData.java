package nl.juiced.guhs.feature.vadsrijk.zone11.raid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * Zone 11 raid: what the raid remembers server-wide ({@code data/guhs/vadsrijk_zone11raid.dat}): which version of Het Hof van Nooitgenoeg is
 * placed and how many clears there were. The running raid (group, stop, queue) is NOT saved: a restart frees the court (like zones 6-10).
 */
public final class Z11RaidData extends net.minecraft.world.level.saveddata.SavedData {
    static final SavedDataType<Z11RaidData> TYPE = GuhSavedData.tagType("vadsrijk_zone11raid", Z11RaidData::new, Z11RaidData::load, Z11RaidData::save);

    public int bouwVersie;
    public int clears;

    public static Z11RaidData get(MinecraftServer server) {
        return GuhSavedData.get(server.overworld(), TYPE, "guhs_vadsrijk_zone11raid");
    }

    public void zet(Runnable r) {
        r.run();
        setDirty();
    }

    private static Z11RaidData load(CompoundTag t) {
        Z11RaidData d = new Z11RaidData();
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
