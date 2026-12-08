package nl.juiced.guhs.feature.vadsrijk.zone11.verhaal;

import java.util.List;

/**
 * Zone 11: the Avonturiersgids pages (lang {@code vadsrijk.npc.gids.<id>.titel / .tekst}), shown only with a zone11_ quest in the log
 * (QuestlogScherm). Empty (z11-contract): the verhaal slice adds them (VERHAAL11 11: zone11_keizerrijk, zone11_dorpen, zone11_pompgordel,
 * zone11_grauwhoven, zone11_hongertrappen, zone11_uitgeholden, zone11_vingers (after r3_7), zone11_burcht (after hq16), zone11_lege_schaal
 * (after hq17), zone11_reizen, zone11_vleugels (after hq18)) and decides per page in {@link #zichtbaar} (spoiler rule: a page only with its quest).
 */
public final class Z11Gids {
    public static final List<String> PAGINAS = List.of();

    private Z11Gids() {
    }

    /** @param log the questlog data as text (QuestlogScherm): only what is in there may be talked about */
    public static boolean zichtbaar(String pagina, String log) {
        return log.contains("zone11_");
    }
}
