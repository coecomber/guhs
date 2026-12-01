package nl.juiced.guhs.feature.vadsrijk.zone9.verhaal;

import java.util.List;

/**
 * Zone 9: the Avonturiersgids pages (lang {@code vadsrijk.npc.gids.<id>.titel / .tekst}), shown only with a z9_ quest in the log. (Part B:
 * npc.client.QuestlogScherm adds them, after zone 8's version of that file is merged.)
 */
public final class Z9Gids {
    public static final List<String> PAGINAS = List.of("z9_boek", "z9_slotregels", "z9_sprookjes", "z9_doornguhsje", "z9_koets");

    private Z9Gids() {
    }

    /** @param log the questlog data as text (QuestlogScherm): only what is in there may be talked about */
    public static boolean zichtbaar(String pagina, String log) {
        return log.contains("z9_") && (!pagina.equals("z9_doornguhsje") || log.contains("z9_do1_zzz") || log.contains("z9_doorn_gevonden"));
    }
}
