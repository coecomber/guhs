package nl.juiced.guhs.feature.vadsrijk.zone8.wapen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * Every coat of arms ({@code guhs:vr_z8_wapens} in the overworld), by account. On purpose NOT in Guhwinter's TekeningenData: an older
 * version of the mod would refuse a 32 x 32 drawing there and lose every Sinterklaas drawing with it.
 */
public final class Z8WapenData extends SavedData {
    public static final Codec<Z8WapenData> CODEC = Wapen.CODEC.listOf().xmap(Z8WapenData::new, d -> List.copyOf(d.wapens.values()));
    public static final SavedDataType<Z8WapenData> TYPE = GuhSavedData.type("vr_z8_wapens", Z8WapenData::new, CODEC);

    private final Map<UUID, Wapen> wapens = new LinkedHashMap<>();

    public Z8WapenData() {
    }

    private Z8WapenData(List<Wapen> lijst) {
        lijst.forEach(w -> wapens.put(w.maker(), w));
    }

    public static Z8WapenData van(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    @Nullable
    public Wapen get(UUID account) {
        return wapens.get(account);
    }

    public void zet(Wapen w) {
        wapens.put(w.maker(), w);
        setDirty();
    }

    public boolean wis(UUID account) {
        boolean weg = wapens.remove(account) != null;
        if (weg) {
            setDirty();
        }
        return weg;
    }

    public List<Wapen> alle() {
        return List.copyOf(wapens.values());
    }

    /** The row of honour: every knight with arms, first knighted first. */
    public List<Wapen> ridders() {
        List<Wapen> l = new ArrayList<>(wapens.values());
        l.removeIf(w -> w.ridder() <= 0);
        l.sort(Comparator.comparingLong(Wapen::ridder).thenComparing(Wapen::maker));
        return l;
    }
}
