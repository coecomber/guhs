package nl.juiced.guhs.feature.guhscape.inv;

import java.util.Optional;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nl.juiced.guhs.feature.guhscape.kern.GsSpelerData;

/**
 * STUB by the kern slice (CONTRACT_POC.md API, signatures exact); at the merge THE UI SLICE'S VERSION WINS. 28 slots in
 * {@link GsSpelerData#inventarisTag()} (one stack per slot, no stacking), no sync and nothing to see.
 */
public final class GsInventaris {
    public static final int VAKKEN = 28;

    private GsInventaris() {
    }

    public static boolean voegToe(ServerPlayer p, ItemStack st) {
        if (st.isEmpty()) {
            return true;
        }
        CompoundTag t = GsSpelerData.van(p).inventarisTag();
        for (int i = 0; i < VAKKEN; i++) {
            if (!t.contains("v" + i)) {
                Optional<Tag> s = ItemStack.CODEC.encodeStart(p.registryAccess().createSerializationContext(NbtOps.INSTANCE), st.copy()).result();
                if (s.isEmpty()) {
                    return false;
                }
                t.put("v" + i, s.get());
                return true;
            }
        }
        nl.juiced.guhs.feature.guhscape.bericht.GsBericht.stuur(p, "gui.guhs.guhscape.inventaris_vol");
        return false;
    }

    public static boolean heeftRuimte(ServerPlayer p) {
        CompoundTag t = GsSpelerData.van(p).inventarisTag();
        for (int i = 0; i < VAKKEN; i++) {
            if (!t.contains("v" + i)) {
                return true;
            }
        }
        return false;
    }
}
