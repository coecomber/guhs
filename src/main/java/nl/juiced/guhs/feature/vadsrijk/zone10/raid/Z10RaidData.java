package nl.juiced.guhs.feature.vadsrijk.zone10.raid;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * Zone 10 raid: what the raid remembers server-wide ({@code data/guhs/vadsrijk_zone10raid.dat}): which version of De Grote Pers is placed and
 * how many clears there were. The running raid (group, stop, queue) is NOT saved: a restart frees the Pers (like zones 6-8).
 */
public final class Z10RaidData extends SavedData {
    static final SavedDataType<Z10RaidData> TYPE = GuhSavedData.tagType("vadsrijk_zone10raid", Z10RaidData::new, Z10RaidData::load, Z10RaidData::save);

    public int bouwVersie;
    public int clears;

    public static Z10RaidData get(MinecraftServer server) {
        return GuhSavedData.get(server.overworld(), TYPE, "guhs_vadsrijk_zone10raid");
    }

    public void zet(Runnable r) {
        r.run();
        setDirty();
    }

    private static Z10RaidData load(CompoundTag t) {
        Z10RaidData d = new Z10RaidData();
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
