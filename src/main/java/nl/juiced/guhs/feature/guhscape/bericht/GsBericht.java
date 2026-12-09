package nl.juiced.guhs.feature.guhscape.bericht;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * STUB by the kern slice (CONTRACT_POC.md API, signature exact); at the merge THE UI SLICE'S VERSION WINS. A game message: a lang
 * key (when it is one) or plain text, into the normal chat.
 */
public final class GsBericht {
    private GsBericht() {
    }

    public static void stuur(ServerPlayer p, String sleutelOfTekst) {
        boolean sleutel = sleutelOfTekst.indexOf(' ') < 0 && sleutelOfTekst.indexOf('.') > 0;
        p.sendSystemMessage(sleutel ? Component.translatable(sleutelOfTekst) : Component.literal(sleutelOfTekst));
    }
}
