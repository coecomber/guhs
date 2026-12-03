package nl.juiced.guhs.feature.vadsrijk.zone10.verhaal;

import java.util.List;

/**
 * Zone 10: the Avonturiersgids pages (lang {@code vadsrijk.npc.gids.<id>.titel / .tekst}), shown only with a zone10_ quest in the log
 * (QuestlogScherm). A page only once its moment is there (VERHAAL10 11, the spoiler rule of zone 8): Het Vergeten Rijk after hq04, Nogdieper
 * after vr1, the heart with hq06, De Grote Pers with hq07, De Diepe Mijn once Schacht Nul is open.
 */
public final class Z10Gids {
    public static final List<String> PAGINAS = List.of("zone10_holle_berg", "zone10_onderdak", "zone10_glimgrot", "zone10_dieptal", "zone10_vergeten_rijk",
            "zone10_nogdieper", "zone10_bergeshart", "zone10_pers", "zone10_reizen", "zone10_diepe_mijn");

    private Z10Gids() {
    }

    /** @param log the questlog data as text (QuestlogScherm): only what is in there may be talked about */
    public static boolean zichtbaar(String pagina, String log) {
        if (!log.contains("zone10_")) {
            return false;
        }
        return switch (pagina) {
            case "zone10_vergeten_rijk" -> log.contains("zone10_rijk_gevonden") || log.contains("zone10_hq05_wiewil");
            case "zone10_nogdieper" -> log.contains("zone10_vr1_scherven");
            case "zone10_bergeshart" -> log.contains("zone10_hq06_bergeshart");
            case "zone10_pers" -> log.contains("zone10_hq07_pers");
            case "zone10_diepe_mijn" -> log.contains("zone10_schacht_nul") || log.contains("zone10_hq06_bergeshart");
            default -> true;
        };
    }
}
