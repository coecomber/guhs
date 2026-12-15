package nl.juiced.guhs.feature.guhscape.guhschool;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The Guhschool tutorial's texts: {@code T("bos.1", "Psst...")} (key, Dutch text) is the lang key
 * {@code gui.guhs.guhscape.guhschool.tut.bos.1} with its Dutch text right here as the fallback. The Dutch text in the code is the
 * source: {@code tools/features/guhscape_tutorial.py} reads every {@code T("key", "text")} out of the guhschool sources and writes
 * them into nl_nl and en_us (same Dutch text). Keep the key and the text each ONE plain string literal (no concatenation).
 */
public final class GsTT {
    public static final String VOOR = "gui.guhs.guhscape.guhschool.tut.";

    private GsTT() {
    }

    public static MutableComponent T(String sleutel, String nl, Object... args) {
        return Component.translatableWithFallback(VOOR + sleutel, nl, args);
    }
}
