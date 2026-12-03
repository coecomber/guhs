package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.List;

/**
 * Zone 10: the Avonturiersgids pages (lang {@code vadsrijk.npc.gids.<id>.titel / .tekst}), shown only with a zone10_ quest in the log
 * (QuestlogScherm). Empty (z10-contract): the verhaal slice adds them (VERHAAL10 11: zone10_holle_berg, zone10_onderdak, zone10_glimgrot,
 * zone10_dieptal, zone10_vergeten_rijk (after hq04), zone10_nogdieper (after vr1), zone10_bergeshart, zone10_pers (after hq07),
 * zone10_reizen, zone10_diepe_mijn (after hq05)) and decides per page in {@link #zichtbaar}.
 */
public final class Z10Gids {
    public static final List<String> PAGINAS = List.of();

    private Z10Gids() {
    }

    /** @param log the questlog data as text (QuestlogScherm): only what is in there may be talked about */
    public static boolean zichtbaar(String pagina, String log) {
        return log.contains("zone10_");
    }
}
