package nl.juiced.guhs.feature.guhscape.client.instellingen;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import nl.juiced.guhs.feature.guhscape.bericht.GsBericht;
import nl.juiced.guhs.feature.guhscape.client.ui.GsUiStaat;

/**
 * Guhscape settings: the chat filters (on top of the chat panel's own Alles / Spel / Openbaar buttons):
 * <ul>
 *   <li>Spel: Alles / Gefilterd (the same game message right after itself is shown once: no column of "Je hakt wat hout.");</li>
 *   <li>Publiek: Aan / Uit (other players' chat);</li>
 *   <li>Ruilen: Aan / Uit (trade requests: any message whose lang key contains {@code .ruil}; none exist yet, the trade slice
 *   only has to use such a key).</li>
 * </ul>
 * Called from {@code GsChatPaneel.teken} for every message, oldest first, every frame.
 */
public final class GsChatFilters {
    private static String vorigeSpel;

    private GsChatFilters() {
    }

    public static boolean toon(GsUiStaat.Regel r, List<GsUiStaat.Regel> alle) {
        if (!alle.isEmpty() && alle.get(0) == r) {
            vorigeSpel = null;   // (a new pass over the list)
        }
        int soort = r.soort();
        if (ruilen(r.tekst())) {
            return GsInstellingLijst.getal(GsInstellingLijst.CHAT_RUILEN) == 0;
        }
        if (soort == GsBericht.OPENBAAR) {
            return GsInstellingLijst.getal(GsInstellingLijst.CHAT_PUBLIEK) == 0;
        }
        if (soort == GsBericht.SPEL) {
            String t = r.tekst().getString();
            boolean dubbel = t.equals(vorigeSpel);
            vorigeSpel = t;
            return !dubbel || GsInstellingLijst.getal(GsInstellingLijst.CHAT_SPEL) == 0;
        }
        return true;
    }

    private static boolean ruilen(Component c) {
        return c.getContents() instanceof TranslatableContents t && t.getKey().contains(".ruil");
    }
}
