package nl.juiced.guhs.feature.vadsrijk.zone11.kleur.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Zone 11 kleur, client options (config/guhs-vadsrijk-keizerrijk.toml, and in the Vadsrijk menu tab Instellingen):
 * <ul>
 * <li>{@code grauwfilter}: the light desaturation over the screen in grey land (toegankelijkheid: off for who finds it tiring);</li>
 * <li>{@code golf}: on = the wave rolls over the land (~18 s), off = a white flash and the land is coloured at once (weak pc).</li>
 * </ul>
 */
public final class Z11KleurConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue FILTER;
    public static final ModConfigSpec.BooleanValue GOLF;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        FILTER = b.comment("Het Keizerrijk: a light grey filter over the screen in grey land (fades as you free the land). Off = only the fog.")
                .translation("guhs.configuration.keizerrijkFilter")
                .define("keizerrijkFilter", true);
        GOLF = b.comment("Het Keizerrijk: true = the recolour wave rolls over the land; false = a white flash and it is coloured at once.")
                .translation("guhs.configuration.keizerrijkGolf")
                .define("keizerrijkGolf", true);
        SPEC = b.build();
    }

    private Z11KleurConfig() {
    }

    public static boolean filter() {
        return !SPEC.isLoaded() || FILTER.get();
    }

    public static boolean kort() {
        return SPEC.isLoaded() && !GOLF.get();
    }
}
