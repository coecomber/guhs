package nl.juiced.guhs.feature.guhscape.kern;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * STUB by the ui slice (CONTRACT_POC.md "Player data"): kern owns the real attachment {@code GsSpelerData}; at the merge
 * KERN'S VERSION WINS. This stub keeps the two reserved compounds in the player's persistent data so ui can be tested alone.
 * <p>ui only uses {@link #van}, {@link #skillsTag()} and {@link #inventarisTag()}, and mutates the returned tags IN PLACE: kern's
 * getters must return the live (stored) compound, not a copy.
 */
public final class GsSpelerData {
    private static final String STUB = "guhs_gs_ui_stub";
    private final CompoundTag root;

    private GsSpelerData(CompoundTag root) {
        this.root = root;
    }

    public static GsSpelerData van(ServerPlayer p) {
        CompoundTag pd = p.getPersistentData();
        if (pd.getCompound(STUB).isEmpty()) {
            pd.put(STUB, new CompoundTag());
        }
        return new GsSpelerData(pd.getCompound(STUB).orElseThrow());
    }

    public CompoundTag skillsTag() {
        return sub("skills");
    }

    public CompoundTag inventarisTag() {
        return sub("inventaris");
    }

    private CompoundTag sub(String naam) {
        if (root.getCompound(naam).isEmpty()) {
            root.put(naam, new CompoundTag());
        }
        return root.getCompound(naam).orElseThrow();
    }
}
