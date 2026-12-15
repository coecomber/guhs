package nl.juiced.guhs.feature.guhguhgo;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import nl.juiced.guhs.feature.titels.Titels;
import nl.juiced.guhs.quest.GuhQuests;

/**
 * 1.13.1 GuhGuh GO: the titles the app gives (through {@link GoKoppeling}). Unlike the other titles there is no progress
 * in the world to read: the title is a flag in the player's saved data ({@link #KEY}, comma separated ids), set when the
 * reward is delivered. Names {@code gui.guhs.titels.naam.<id>}, hints {@code gui.guhs.titels.hint.<id>}
 * (tools/features/guhguhgo.py). The ids are fixed: the API (app/src/lib/mc/prestaties.ts) sends them.
 */
public final class GoTitels {
    /** The titles from GuhGuh GO this player has (saved, survives dying). */
    public static final String KEY = "guhs_go_titels";

    public static final String PIONIER = "go_pionier", GUHJAGER = "go_guhjager", OMVADSER = "go_omvadser", EIERBROEDER = "go_eierbroeder",
            MAATJE = "go_maatje", KASTELENRIDDER = "go_kastelenridder";

    /** id, colour, icon (an item the mod already has). */
    private static final Object[][] TITELS = {
            {PIONIER, ChatFormatting.LIGHT_PURPLE, "guhs:knuffel_normal"},
            {GUHJAGER, ChatFormatting.GOLD, "guhs:vlaggetjes"},
            {OMVADSER, ChatFormatting.AQUA, "guhs:knuffel_mint"},
            {EIERBROEDER, ChatFormatting.YELLOW, "guhs:knuffel_zeemeerguh"},
            {MAATJE, ChatFormatting.RED, "guhs:knuffel_golden"},
            {KASTELENRIDDER, ChatFormatting.DARK_AQUA, "guhs:knuffel_koning"},
    };

    public static final List<String> IDS = Arrays.stream(TITELS).map(r -> (String) r[0]).toList();

    private GoTitels() {
    }

    static void registreer() {
        for (Object[] r : TITELS) {
            String id = (String) r[0];
            Titels.registreer(new Titels.Titel(id, "gui.guhs.titels.naam." + id, (ChatFormatting) r[1], (String) r[2], p -> heeft(p, id)));
        }
    }

    public static boolean isGoTitel(String id) {
        return IDS.contains(id);
    }

    static Set<String> van(ServerPlayer p) {
        Set<String> s = new LinkedHashSet<>(Arrays.asList(GuhQuests.saved(p).getStringOr(KEY, "").split(",")));
        s.remove("");
        return s;
    }

    public static boolean heeft(ServerPlayer p, String id) {
        return van(p).contains(id);
    }

    /**
     * Unlocks a GuhGuh GO title, quietly for the titles system (it is marked as already announced, so the general "Nieuwe
     * titel" line doesn't come too: {@link GoKoppeling} says it in its own words). False = unknown id or had it already.
     */
    static boolean geef(ServerPlayer p, String id) {
        if (!isGoTitel(id)) {
            return false;
        }
        Set<String> s = van(p);
        if (!s.add(id)) {
            return false;
        }
        CompoundTag saved = GuhQuests.saved(p);
        saved.putString(KEY, String.join(",", s));
        if (saved.contains(Titels.BEKEND)) {
            Set<String> bekend = new LinkedHashSet<>(Arrays.asList(saved.getStringOr(Titels.BEKEND, "").split(",")));
            bekend.remove("");
            bekend.add(id);
            saved.putString(Titels.BEKEND, String.join(",", bekend));
        }
        Titels.kijk(p);                                         // (the name refreshes if this is now the title that shows)
        nl.juiced.guhs.feature.titels.TitelsPayloads.sync(p);   // (the Guhdex tab knows it at once)
        return true;
    }
}
