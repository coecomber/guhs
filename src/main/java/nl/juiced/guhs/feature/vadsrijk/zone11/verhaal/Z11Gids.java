package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import java.util.List;

/**
 * Zone 11: the Avonturiersgids pages (lang {@code vadsrijk.npc.gids.<id>.titel / .tekst}), shown only with a zone11_ quest in the log
 * (QuestlogScherm). A page only once its moment is there (VERHAAL11 11, the spoiler rule): the Pompgordel with hq05, Grauwhoven with hq09, the
 * stair with hq13, De Vingers with r3_7, Burcht Nooitgenoeg after hq16 (hq17 in the log), De Lege Schaal after the finale, Vleugels after hq18.
 */
public final class Z11Gids {
    public static final List<String> PAGINAS = List.of("zone11_keizerrijk", "zone11_dorpen", "zone11_pompgordel", "zone11_grauwhoven", "zone11_hongertrappen",
            "zone11_uitgeholden", "zone11_vingers", "zone11_burcht", "zone11_lege_schaal", "zone11_reizen", "zone11_vleugels");

    private Z11Gids() {
    }

    /** @param log the questlog data as text (QuestlogScherm): only what is in there may be talked about */
    public static boolean zichtbaar(String pagina, String log) {
        if (!log.contains("zone11_")) {
            return false;
        }
        return switch (pagina) {
            case "zone11_pompgordel" -> log.contains("zone11_hq05_ringvingerpoort");
            case "zone11_grauwhoven" -> log.contains("zone11_hq09_wijsvingerpoort");
            case "zone11_hongertrappen" -> log.contains("zone11_hq13_lange_vingerpoort");
            case "zone11_vingers" -> log.contains("zone11_r3_7_archief");
            case "zone11_burcht" -> log.contains("zone11_hq17_lege_schaal");
            case "zone11_lege_schaal" -> log.contains("keizer_verslagen") || log.contains("zone11_hq18_thuis");
            case "zone11_vleugels" -> log.contains("zone11_klaar");
            default -> true;
        };
    }
}
