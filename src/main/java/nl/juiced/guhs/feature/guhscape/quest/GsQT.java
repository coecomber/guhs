package nl.juiced.guhs.feature.guhscape.quest;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The quests' texts: {@code T("kok.start1", "Nee. Nee nee nee.")} is the lang key {@code gui.guhs.guhscape.quest.kok.start1} with
 * its Dutch text right here as the fallback. The Dutch text in the code is the source: {@code tools/features/guhscape_quests.py}
 * reads every {@code T("key", "text")} out of the quest sources and writes them into nl_nl and en_us (same Dutch text). Keep the
 * key and the text each ONE plain string literal (no concatenation), so the tool finds them.
 */
public final class GsQT {
    public static final String VOOR = "gui.guhs.guhscape.quest.";

    private GsQT() {
    }

    public static MutableComponent T(String sleutel, String nl, Object... args) {
        return Component.translatableWithFallback(VOOR + sleutel, nl, args);
    }
}
