package nl.juiced.guhs.feature.guhscape.bericht;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.guhscape.ui.GsUiPayloads;

/**
 * Guhscape: game messages ("Je hakt wat hout.") for the chat panel bottom left. Outside the interface (not in Guhscape, no ui
 * test) the client puts them in the normal chat instead.
 */
public final class GsBericht {
    /** Kinds (colour in the chat panel): a normal game message, a level up, a warning, a player's chat line. */
    public static final int SPEL = 0, LEVEL = 1, LET_OP = 2, OPENBAAR = 3;

    private GsBericht() {
    }

    /**
     * A game message: a lang key (one word with a dot inside, e.g. {@code guhscape.bericht.inventaris_vol}) is translated, anything
     * else is sent as plain text.
     */
    public static void stuur(ServerPlayer p, String sleutelOfTekst) {
        stuur(p, alsTekst(sleutelOfTekst), SPEL);
    }

    public static void stuur(ServerPlayer p, Component tekst) {
        stuur(p, tekst, SPEL);
    }

    public static void stuur(ServerPlayer p, Component tekst, int soort) {
        GsUiPayloads.stuur(p, new GsUiPayloads.Bericht(tekst, soort));
    }

    /** Key or text: a key has no spaces and a dot somewhere in the middle ("Njeg." is text). */
    public static Component alsTekst(String s) {
        int punt = s.indexOf('.');
        boolean sleutel = !s.isEmpty() && s.indexOf(' ') < 0 && punt > 0 && punt < s.length() - 1;
        return sleutel ? Component.translatable(s) : Component.literal(s);
    }
}
