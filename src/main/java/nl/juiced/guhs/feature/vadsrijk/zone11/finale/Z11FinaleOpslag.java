package nl.juiced.guhs.feature.vadsrijk.zone11.finale;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import nl.juiced.guhs.storage.GuhSavedData;

/**
 * Zone 11 finale: what the server remembers ({@code data/guhs_vadsrijk_zone11finale.dat}): which slots of {@link Z11FinalePlekken} have the
 * copy of the Schaal standing (bit per slot, and the version of {@link Z11FinaleKom}) and how many finales were finished. Running finales are
 * not saved: a restart ends them (the player's own phase is in his character data).
 */
public final class Z11FinaleOpslag extends SavedData {
    static final SavedDataType<Z11FinaleOpslag> TYPE = GuhSavedData.tagType("vadsrijk_zone11finale", Z11FinaleOpslag::new, Z11FinaleOpslag::load,
            Z11FinaleOpslag::save);

    public int gebouwd;
    public int versie;
    public int klaar;

    public static Z11FinaleOpslag get(MinecraftServer server) {
        return GuhSavedData.get(server.overworld(), TYPE, "guhs_vadsrijk_zone11finale");
    }

    public boolean staat(int slot) {
        return versie == Z11FinaleKom.VERSIE && (gebouwd >> slot & 1) != 0;
    }

    public void zet(Runnable r) {
        r.run();
        setDirty();
    }

    private static Z11FinaleOpslag load(CompoundTag t) {
        Z11FinaleOpslag d = new Z11FinaleOpslag();
        d.gebouwd = t.getIntOr("gebouwd", 0);
        d.versie = t.getIntOr("versie", 0);
        d.klaar = t.getIntOr("klaar", 0);
        return d;
    }

    private CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("gebouwd", gebouwd);
        t.putInt("versie", versie);
        t.putInt("klaar", klaar);
        return t;
    }
}
