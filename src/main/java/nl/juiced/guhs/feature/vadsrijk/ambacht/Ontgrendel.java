package nl.juiced.guhs.feature.vadsrijk.ambacht;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.vadsrijk.zonepoort.ZonePoort;

/**
 * 1.11 "om de 2-3 levels iets nieuws": what an ambacht level opens, said at the level-up ("Nieuw op niveau 72: Teslabol (naar huis)").
 * Only while zone 7 is open on the server ({@link AmbachtXp#OPEN_TIER} 7) and never of a zone (or tier) the player has not been to yet.
 */
public final class Ontgrendel {
    /** At most this many names in one line. */
    public static final int MAX = 6;

    private Ontgrendel() {
    }

    /** The recipes of this ambacht that open on a level in (van, tot] (story items not: their step shows them). */
    public static List<Recepten.Recept> recepten(Ambacht a, int van, int tot) {
        List<Recepten.Recept> l = new ArrayList<>();
        for (Recepten.Recept r : Recepten.ALLE.values()) {
            if (r.ambacht() == a && r.level() > van && r.level() <= tot && !r.soort().equals("verhaal")) {
                l.add(r);
            }
        }
        return l;
    }

    /** The continent's spot groups of this ambacht whose own level is in (van, tot]. */
    public static List<AmbachtPlekken.Groep> plekken(Ambacht a, int van, int tot) {
        List<AmbachtPlekken.Groep> l = new ArrayList<>();
        for (AmbachtPlekken.Groep g : AmbachtPlekken.GROEPEN) {
            if (g.eigenLevel() && g.ambacht() == a && g.level() > van && g.level() <= tot) {
                l.add(g);
            }
        }
        return l;
    }

    /** The line of a level-up from {@code voor} to {@code na} (null: nothing new, or zone 7 is closed). */
    @Nullable
    static Component regel(ServerPlayer p, Ambacht a, int voor, int na) {
        if (AmbachtXp.OPEN_TIER < 7) {
            return null;
        }
        int zone = ZonePoort.hoogste(p);
        List<Component> namen = new ArrayList<>();
        for (Recepten.Recept r : recepten(a, voor, na)) {
            if ((r.tier() < 6 || r.tier() <= zone) && (!PiepHaken.recept(r) || PiepHaken.kent(p))) {
                namen.add(Component.translatable(r.naamKey()));
            }
        }
        for (AmbachtPlekken.Groep g : plekken(a, voor, na)) {
            if (PiepHaken.is(g) ? PiepHaken.kent(p) : g.zone() <= zone) {
                namen.add(Component.translatable("vadsrijk.ambacht.groep." + g.id()));
            }
        }
        if (namen.isEmpty()) {
            return null;
        }
        MutableComponent rij = Component.empty();
        for (int i = 0; i < Math.min(MAX, namen.size()); i++) {
            rij.append(i == 0 ? Component.empty() : Component.literal(", ")).append(namen.get(i));
        }
        if (namen.size() > MAX) {
            rij.append(Component.translatable("vadsrijk.ambacht.level_nieuw.meer", namen.size() - MAX));
        }
        return Component.translatable("vadsrijk.ambacht.level_nieuw", na, rij).withStyle(ChatFormatting.LIGHT_PURPLE);
    }
}
