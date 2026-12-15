package nl.juiced.guhs.feature.guhscape.ritme;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * SavedData {@code guhs:gs_ritme} (with the guhscape level): the scoreboard (best time in game ticks + who, per level) and which
 * arena slots are built (version).
 */
public final class RitmeData extends SavedData {
    public static final SavedDataType<RitmeData> TYPE = GuhSavedData.tagType("gs_ritme", RitmeData::new, RitmeData::load, RitmeData::save);

    /** Best time per level (game ticks; 0 = nobody yet) and the name that set it. */
    public final int[] beste = new int[RitmeNiveau.values().length];
    public final String[] naam = new String[RitmeNiveau.values().length];
    /** Built version per arena slot (0 = not built). */
    public final int[] gebouwd = new int[RitmeArena.SLOTS];

    public RitmeData() {
        java.util.Arrays.fill(naam, "");
    }

    public static RitmeData van(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** A finished fight: true = a new record for this level (saved). */
    public boolean probeer(RitmeNiveau n, int ticks, String wie) {
        int i = n.ordinal();
        if (ticks <= 0 || (beste[i] > 0 && ticks >= beste[i])) {
            return false;
        }
        beste[i] = ticks;
        naam[i] = wie;
        setDirty();
        return true;
    }

    private CompoundTag save() {
        CompoundTag t = new CompoundTag();
        for (RitmeNiveau n : RitmeNiveau.values()) {
            t.putInt("beste_" + n.id(), beste[n.ordinal()]);
            t.putString("naam_" + n.id(), naam[n.ordinal()]);
        }
        t.putIntArray("gebouwd", gebouwd.clone());
        return t;
    }

    private static RitmeData load(CompoundTag t) {
        RitmeData d = new RitmeData();
        for (RitmeNiveau n : RitmeNiveau.values()) {
            d.beste[n.ordinal()] = t.getIntOr("beste_" + n.id(), 0);
            d.naam[n.ordinal()] = t.getStringOr("naam_" + n.id(), "");
        }
        int[] g = t.getIntArray("gebouwd").orElse(new int[0]);
        System.arraycopy(g, 0, d.gebouwd, 0, Math.min(g.length, d.gebouwd.length));
        return d;
    }
}
